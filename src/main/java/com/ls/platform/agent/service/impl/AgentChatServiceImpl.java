package com.ls.platform.agent.service.impl;

import com.ls.platform.agent.domain.dto.AgentChatCommand;
import com.ls.platform.agent.domain.entity.AgentReplyEntity;
import com.ls.platform.agent.exception.AgentException;
import com.ls.platform.agent.exception.BizException;
import com.ls.platform.agent.exception.ErrorCode;
import com.ls.platform.agent.exception.ValidationException;
import com.ls.platform.agent.mapper.AgentMsgMapper;
import com.ls.platform.agent.service.AgentChatService;
import io.agentscope.core.agent.Agent;
import io.agentscope.core.message.Msg;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.stereotype.Service;

import java.time.Duration;

/**
 * Agent 对话服务实现。
 */
@Service
@RequiredArgsConstructor
@ConditionalOnBean(Agent.class)
public class AgentChatServiceImpl implements AgentChatService {

    private static final Duration DEFAULT_TIMEOUT = Duration.ofSeconds(60);
    private final Agent agent;

    /**
     * 执行一次对话调用并返回 Agent 输出消息。
     *
     * @param command 对话命令 DTO
     * @return 对话结果实体
     */
    @Override
    public AgentReplyEntity chat(AgentChatCommand command) {
        if (command == null || command.getMessage() == null || command.getMessage().isBlank()) {
            throw new ValidationException(ErrorCode.INVALID_ARGUMENT, "message 不能为空");
        }
        Msg input = AgentMsgMapper.userInput(command.getMessage(), command.getUserName());
        try {
            Msg output = agent.call(input).block(DEFAULT_TIMEOUT);
            if (output == null) {
                throw new AgentException(ErrorCode.AGENT_EXECUTION_FAILED, "Agent 未返回有效响应");
            }
            return AgentReplyEntity.builder()
                    .agentId(agent.getAgentId())
                    .agentName(agent.getName())
                    .reply(output.getTextContent())
                    .timestamp(output.getTimestamp())
                    .build();
        } catch (AgentException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            throw new BizException(ErrorCode.SERVICE_ERROR, "服务处理失败", exception);
        }
    }
}
