package com.ls.platform.agent.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

import java.util.ArrayList;
import java.util.List;

/**
 * AgentScope 集成配置。
 */
@Data
@Component
@Validated
@ConfigurationProperties(prefix = "agentscope")
public class AgentScopeProperties {

    @NotNull
    private Boolean enabled = Boolean.TRUE;

    @Valid
    @NotNull
    private ModelProperties model = new ModelProperties();

    @Valid
    @NotNull
    private CapabilityProperties capability = new CapabilityProperties();

    /**
     * 校验在启用 AgentScope 时必须提供模型 API Key。
     *
     * @return 校验结果
     */
    @AssertTrue(message = "AgentScope 启用时，必须配置 agentscope.model.api-key")
    public boolean isApiKeyPresentWhenEnabled() {
        if (Boolean.FALSE.equals(enabled)) {
            return true;
        }
        return model != null && model.apiKey != null && !model.apiKey.isBlank();
    }

    /**
     * 模型配置。
     */
    @Data
    public static class ModelProperties {

        @NotBlank
        private String provider = "dashscope";

        @NotBlank
        private String modelName = "qwen-max";

        private String apiKey;

        private String baseUrl;

        @NotNull
        private Boolean stream = Boolean.TRUE;
    }

    /**
     * 能力开关配置。
     */
    @Data
    public static class CapabilityProperties {

        @Valid
        @NotNull
        private SkillProperties skill = new SkillProperties();

        @Valid
        @NotNull
        private McpProperties mcp = new McpProperties();
    }

    /**
     * Skill 配置。
     */
    @Data
    public static class SkillProperties {

        @NotNull
        private Boolean enabled = Boolean.TRUE;

        @NotNull
        private List<String> defaultEnabledSkills = new ArrayList<>();
    }

    /**
     * MCP 配置。
     */
    @Data
    public static class McpProperties {

        @NotNull
        private Boolean enabled = Boolean.FALSE;

        private String serverUrl = "";

        /**
         * 校验 MCP 启用时必须配置服务地址。
         *
         * @return 校验结果
         */
        @AssertTrue(message = "启用 MCP 时，必须配置 agentscope.capability.mcp.server-url")
        public boolean isServerUrlPresentWhenEnabled() {
            if (Boolean.FALSE.equals(enabled)) {
                return true;
            }
            return serverUrl != null && !serverUrl.isBlank();
        }
    }
}
