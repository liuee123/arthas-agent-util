package com.ls.platform.agent.config;

import io.agentscope.core.ReActAgent;
import io.agentscope.core.agent.Agent;
import io.agentscope.core.model.DashScopeChatModel;
import io.agentscope.core.model.Model;
import io.agentscope.core.model.OllamaChatModel;
import io.agentscope.core.model.OpenAIChatModel;
import io.agentscope.core.skill.AgentSkill;
import io.agentscope.core.skill.SkillBox;
import io.agentscope.core.skill.repository.ClasspathSkillRepository;
import io.agentscope.core.tool.Toolkit;
import io.agentscope.core.tool.mcp.McpClientBuilder;
import io.agentscope.core.tool.mcp.McpClientWrapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.nio.file.InvalidPathException;
import java.lang.reflect.Method;
import java.time.Duration;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * AgentScope 运行时装配配置。
 */
@Slf4j
@Configuration
@ConditionalOnProperty(prefix = "agentscope", name = "enabled", havingValue = "true")
public class AgentScopeRuntimeConfiguration {

    private static final String DEFAULT_AGENT_NAME = "arthas-agent";
    private static final String DEFAULT_MCP_NAME = "default-mcp";
    private static final Duration MCP_REGISTER_TIMEOUT = Duration.ofSeconds(20);

    /**
     * 创建 Agent 使用的模型 Bean。
     *
     * @param properties AgentScope 配置
     * @return 模型实例
     */
    @Bean
    public Model agentScopeModel(AgentScopeProperties properties) {
        AgentScopeProperties.ModelProperties modelProperties = properties.getModel();
        String provider = modelProperties.getProvider().toLowerCase(Locale.ROOT);

        return switch (provider) {
            case "dashscope" -> {
                var builder = DashScopeChatModel.builder()
                        .apiKey(modelProperties.getApiKey())
                        .baseUrl(modelProperties.getBaseUrl())
                        .modelName(modelProperties.getModelName())
                        .stream(Boolean.TRUE.equals(modelProperties.getStream()));

                yield builder.build();
            }
            case "openai" -> {
                var builder = OpenAIChatModel.builder()
                        .apiKey(modelProperties.getApiKey())
                        .baseUrl(modelProperties.getBaseUrl())
                        .modelName(modelProperties.getModelName())
                        .stream(Boolean.TRUE.equals(modelProperties.getStream()));
                yield builder.build();
            }
            case "ollama" -> {
                var builder = OllamaChatModel.builder()
                        .baseUrl(modelProperties.getBaseUrl())
                        .modelName(modelProperties.getModelName());

                yield builder.build();
            }
            default -> throw new IllegalArgumentException("不支持的模型提供方: " + modelProperties.getProvider());
        };
    }

    /**
     * 创建 MCP 客户端 Bean（按配置开关启用）。
     *
     * @param properties AgentScope 配置
     * @return MCP 客户端实例
     */
    @Bean(destroyMethod = "close")
    @ConditionalOnProperty(prefix = "agentscope.capability.mcp", name = "enabled", havingValue = "true")
    public McpClientWrapper mcpClient(AgentScopeProperties properties) {
        String serverUrl = properties.getCapability().getMcp().getServerUrl();
        McpClientBuilder builder = McpClientBuilder.create(DEFAULT_MCP_NAME).timeout(Duration.ofSeconds(30));
        if (isSseTransport(serverUrl)) {
            return builder.sseTransport(serverUrl).buildSync();
        }
        return builder.streamableHttpTransport(serverUrl).buildSync();
    }

    /**
     * 创建 Toolkit Bean，并在启用时挂载 MCP 客户端。
     *
     * @param mcpClientProvider MCP 客户端提供器
     * @return 工具箱实例
     */
    @Bean
    public Toolkit agentToolkit(ObjectProvider<McpClientWrapper> mcpClientProvider) {
        Toolkit toolkit = new Toolkit();
        McpClientWrapper mcpClient = mcpClientProvider.getIfAvailable();
        if (mcpClient == null) {
            return toolkit;
        }

        toolkit.registerMcpClient(mcpClient).block(MCP_REGISTER_TIMEOUT);
        log.info("MCP 客户端已挂载到 Toolkit，name={}", mcpClient.getName());
        return toolkit;
    }

    /**
     * 创建 SkillBox Bean，并按启用策略注册技能。
     *
     * @param properties AgentScope 配置
     * @param toolkit Toolkit 实例
     * @return 技能盒实例
     */
    @Bean
    public SkillBox skillBox(AgentScopeProperties properties, Toolkit toolkit) {
        SkillBox skillBox = new SkillBox(toolkit);
        AgentScopeProperties.SkillProperties skillProperties = properties.getCapability().getSkill();
        if (Boolean.FALSE.equals(skillProperties.getEnabled())) {
            log.info("Skill 能力已禁用，跳过 SkillBox 技能装配。");
            return skillBox;
        }

        registerSkills(skillBox, skillProperties.getDefaultEnabledSkills());
        return skillBox;
    }

    /**
     * 创建 Agent Bean。
     *
     * @param model 模型实例
     * @param toolkit Toolkit 实例
     * @param skillBox SkillBox 实例
     * @return Agent 实例
     */
    @Bean
    public Agent agent(Model model, Toolkit toolkit, SkillBox skillBox) {
        try {
            return ReActAgent.builder()
                    .name(DEFAULT_AGENT_NAME)
                    .description("Arthas Agent Utility")
                    .model(model)
                    .toolkit(toolkit)
                    .skillBox(skillBox)
                    .build();
        } catch (RuntimeException exception) {
            if (isClasspathSkillUriIssue(exception)) {
                log.warn("检测到 Skill 文件路径在当前系统不可解析，Agent 将以空 SkillBox 继续启动。error={}", exception.getMessage());
                return ReActAgent.builder()
                        .name(DEFAULT_AGENT_NAME)
                        .description("Arthas Agent Utility")
                        .model(model)
                        .toolkit(toolkit)
                        .skillBox(new SkillBox(toolkit))
                        .build();
            }
            throw exception;
        }
    }

    /**
     * 注册技能到 SkillBox。
     *
     * @param skillBox SkillBox 实例
     * @param enabledSkills 配置启用的技能名称或 ID
     */
    private void registerSkills(SkillBox skillBox, List<String> enabledSkills) {
        if (!new ClassPathResource("skills").exists()) {
            log.info("未发现 classpath:/skills 目录，跳过技能装配。");
            return;
        }

        Set<String> allowSet = enabledSkills.stream()
                .map(this::normalizeSkillSelector)
                .filter(StringUtils::hasText)
                .collect(Collectors.toCollection(HashSet::new));
        int registerCount = 0;
        try (ClasspathSkillRepository repository = new ClasspathSkillRepository("skills")) {
            for (AgentSkill agentSkill : repository.getAllSkills()) {
                if (!shouldEnableSkill(agentSkill, allowSet)) {
                    continue;
                }
                skillBox.registerSkill(agentSkill);
                registerCount++;
            }
            log.info("SkillBox 技能装配完成，启用技能数量={}", registerCount);
        } catch (IOException exception) {
            throw new IllegalStateException("加载 classpath:/skills 技能失败", exception);
        } catch (RuntimeException exception) {
            if (isClasspathSkillUriIssue(exception)) {
                log.warn("检测到 ClasspathSkillRepository 在当前环境解析 skills 路径失败，已跳过技能装配。error={}", exception.getMessage());
                return;
            }
            throw exception;
        }
    }

    /**
     * 判断是否为 ClasspathSkillRepository 在 URI 解析阶段触发的已知路径异常。
     *
     * @param exception 运行时异常
     * @return true 表示属于可降级处理的路径异常
     */
    private boolean isClasspathSkillUriIssue(RuntimeException exception) {
        Throwable current = exception;
        while (current != null) {
            String message = current.getMessage();
            if (StringUtils.hasText(message)
                    && message.contains("arthas_classpath:")
                    && (message.contains("Illegal char <:>") || message.contains("InvalidPathException"))) {
                return true;
            }
            if (current instanceof InvalidPathException
                    && StringUtils.hasText(current.getMessage())
                    && current.getMessage().contains("arthas_classpath:")) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }

    /**
     * 判断技能是否应被启用。
     *
     * @param agentSkill 技能实例
     * @param allowSet 配置白名单
     * @return true 表示启用
     */
    private boolean shouldEnableSkill(AgentSkill agentSkill, Set<String> allowSet) {
        if (allowSet.isEmpty()) {
            return true;
        }
        Set<String> aliases = skillAliases(agentSkill);
        for (String allowItem : allowSet) {
            if (aliases.stream().anyMatch(alias -> alias.equals(allowItem) || alias.startsWith(allowItem + "/"))) {
                return true;
            }
        }
        return false;
    }

    /**
     * 生成技能可匹配别名集合（名称、ID 以及归一化层级路径）。
     *
     * @param agentSkill 技能实例
     * @return 技能别名集合
     */
    private Set<String> skillAliases(AgentSkill agentSkill) {
        return Arrays.stream(new String[]{agentSkill.getName(), agentSkill.getSkillId()})
                .map(this::normalizeSkillSelector)
                .filter(StringUtils::hasText)
                .collect(Collectors.toCollection(HashSet::new));
    }

    /**
     * 归一化技能选择器，兼容 `/skills/arthas`、`skills/arthas`、`arthas/` 等写法。
     *
     * @param selector 原始技能选择器
     * @return 归一化后的选择器
     */
    private String normalizeSkillSelector(String selector) {
        if (!StringUtils.hasText(selector)) {
            return "";
        }
        String normalized = selector.trim().replace("\\", "/");
        normalized = normalized.replaceFirst("^/+", "");
        normalized = normalized.replaceFirst("^skills/", "");
        normalized = normalized.replaceFirst("^/+", "");
        normalized = normalized.replaceFirst("/+$", "");
        return normalized;
    }

    /**
     * 根据服务地址判断是否使用 SSE 传输。
     *
     * @param serverUrl MCP 服务地址
     * @return true 表示使用 SSE
     */
    private boolean isSseTransport(String serverUrl) {
        if (!StringUtils.hasText(serverUrl)) {
            return false;
        }
        String normalizedUrl = serverUrl.toLowerCase(Locale.ROOT);
        return normalizedUrl.contains("/sse") || normalizedUrl.contains("transport=sse");
    }


}
