package com.ls.platform.agent.service.impl;

import com.ls.platform.agent.domain.dto.AgentChatCommand;
import com.ls.platform.agent.domain.entity.AgentReplyEntity;
import com.ls.platform.agent.exception.AgentException;
import com.ls.platform.agent.exception.BizException;
import com.ls.platform.agent.exception.ErrorCode;
import com.ls.platform.agent.exception.ValidationException;
import io.agentscope.core.agent.Agent;
import io.agentscope.core.message.Msg;
import io.agentscope.core.message.MsgRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * AgentChatServiceImpl 单元测试。
 */
@ExtendWith(MockitoExtension.class)
class AgentChatServiceImplTest {

    @Mock
    private Agent agent;

    private AgentChatServiceImpl service;

    /**
     * 初始化被测对象。
     */
    @BeforeEach
    void setUp() {
        service = new AgentChatServiceImpl(agent);
    }

    /**
     * 验证 chat 在 Agent 正常返回时可透传输出并正确构建输入消息。
     */
    @Test
    void chatShouldReturnOutputWhenAgentCallSuccess() {
        Msg output = Msg.builder()
                .name("assistant")
                .role(MsgRole.ASSISTANT)
                .textContent("您好，我是助手")
                .timestamp("2026-03-13T12:00:00Z")
                .build();
        when(agent.call(any(Msg.class))).thenReturn(Mono.just(output));
        when(agent.getAgentId()).thenReturn("agent-id");
        when(agent.getName()).thenReturn("agent-name");

        AgentReplyEntity result = service.chat(AgentChatCommand.builder().message("你好").userName("alice").build());

        assertThat(result.getAgentId()).isEqualTo("agent-id");
        assertThat(result.getAgentName()).isEqualTo("agent-name");
        assertThat(result.getReply()).isEqualTo("您好，我是助手");
        assertThat(result.getTimestamp()).isEqualTo("2026-03-13T12:00:00Z");
        ArgumentCaptor<Msg> inputCaptor = ArgumentCaptor.forClass(Msg.class);
        verify(agent).call(inputCaptor.capture());
        verify(agent).getAgentId();
        verify(agent).getName();
        Msg capturedInput = inputCaptor.getValue();
        assertThat(capturedInput.getName()).isEqualTo("alice");
        assertThat(capturedInput.getRole()).isEqualTo(MsgRole.USER);
        assertThat(capturedInput.getTextContent()).isEqualTo("你好");
    }

    /**
     * 验证 chat 在 Agent 返回空结果时抛出 AgentInvocationException。
     */
    @Test
    void chatShouldThrowAgentInvocationExceptionWhenOutputIsNull() {
        when(agent.call(any(Msg.class))).thenReturn(Mono.empty());

        assertThatThrownBy(() -> service.chat(AgentChatCommand.builder().message("你好").userName("alice").build()))
                .isInstanceOf(AgentException.class)
                .hasMessage("Agent 未返回有效响应");
    }

    /**
     * 验证 chat 在底层异常时包装为 AgentInvocationException 并保留根因。
     */
    @Test
    void chatShouldWrapRuntimeExceptionWhenAgentCallFails() {
        RuntimeException rootCause = new RuntimeException("model timeout");
        when(agent.call(any(Msg.class))).thenReturn(Mono.error(rootCause));

        assertThatThrownBy(() -> service.chat(AgentChatCommand.builder().message("你好").userName("alice").build()))
                .isInstanceOf(BizException.class)
                .hasMessage("服务处理失败")
                .hasCause(rootCause);
    }

    /**
     * 验证 chat 在命令参数非法时抛出服务层异常。
     */
    @Test
    void chatShouldThrowServiceExceptionWhenCommandInvalid() {
        assertThatThrownBy(() -> service.chat(AgentChatCommand.builder().message(" ").userName("alice").build()))
                .isInstanceOf(ValidationException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_ARGUMENT);
    }
}
