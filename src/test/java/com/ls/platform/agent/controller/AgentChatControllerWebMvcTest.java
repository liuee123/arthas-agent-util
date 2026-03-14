package com.ls.platform.agent.controller;

import com.ls.platform.agent.config.GlobalExceptionHandler;
import com.ls.platform.agent.domain.dto.AgentChatCommand;
import com.ls.platform.agent.domain.entity.AgentReplyEntity;
import com.ls.platform.agent.exception.AgentException;
import com.ls.platform.agent.exception.ErrorCode;
import com.ls.platform.agent.service.AgentChatService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * AgentChatController 接口测试。
 */
class AgentChatControllerWebMvcTest {

    private MockMvc mockMvc;

    private AgentChatService chatService;

    /**
     * 初始化 MockMvc 与依赖桩对象。
     */
    @BeforeEach
    void setUp() {
        chatService = mock(AgentChatService.class);
        AgentChatController controller = new AgentChatController(chatService);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    /**
     * 验证 chat 接口在请求合法时返回统一成功响应。
     */
    @Test
    void chatShouldReturnSuccessResponseWhenRequestIsValid() throws Exception {
        AgentReplyEntity output = AgentReplyEntity.builder()
                .agentId("agent-1")
                .agentName("helper-agent")
                .reply("已收到")
                .timestamp("2026-03-13T12:00:00Z")
                .build();
        when(chatService.chat(any(AgentChatCommand.class)))
                .thenReturn(output);

        mockMvc.perform(post("/api/v1/agent/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "message": "你好",
                                  "userName": "alice"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.code").value("SUCCESS"))
                .andExpect(jsonPath("$.data.agentId").value("agent-1"))
                .andExpect(jsonPath("$.data.agentName").value("helper-agent"))
                .andExpect(jsonPath("$.data.reply").value("已收到"))
                .andExpect(jsonPath("$.data.timestamp").value("2026-03-13T12:00:00Z"));
    }

    /**
     * 验证 chat 接口在必填字段缺失时返回参数校验错误。
     */
    @Test
    void chatShouldReturnBadRequestWhenMessageIsBlank() throws Exception {
        mockMvc.perform(post("/api/v1/agent/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "message": " "
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("INVALID_ARGUMENT"));
    }

    /**
     * 验证 chat 接口在 Agent 执行异常时映射为 502 错误响应。
     */
    @Test
    void chatShouldReturnBadGatewayWhenAgentExecutionFails() throws Exception {
        when(chatService.chat(any(AgentChatCommand.class)))
                .thenThrow(new AgentException(ErrorCode.AGENT_EXECUTION_FAILED, "模型调用失败"));

        mockMvc.perform(post("/api/v1/agent/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "message": "你好",
                                  "userName": "alice"
                                }
                                """))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("AGENT_EXECUTION_FAILED"))
                .andExpect(jsonPath("$.message").value("模型调用失败"));
    }

    @Test
    void chatStreamShouldReturnRawVoWithSseWhenRequestIsValid() throws Exception {
        AgentReplyEntity output = AgentReplyEntity.builder()
                .agentId("agent-1")
                .agentName("helper-agent")
                .reply("已收到")
                .timestamp("2026-03-13T12:00:00Z")
                .build();
        when(chatService.chat(any(AgentChatCommand.class)))
                .thenReturn(output);

        MvcResult mvcResult = mockMvc.perform(post("/api/v1/agent/chat/stream")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "message": "你好",
                                  "userName": "alice"
                                }
                                """))
                .andExpect(request().asyncStarted())
                .andReturn();

        mockMvc.perform(asyncDispatch(mvcResult))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_EVENT_STREAM))
                .andExpect(content().string(containsString("\"agentId\":\"agent-1\"")))
                .andExpect(content().string(containsString("\"agentName\":\"helper-agent\"")))
                .andExpect(content().string(containsString("\"reply\":\"已收到\"")));
    }

    @Test
    void chatStreamShouldReturnBadRequestWhenMessageIsBlank() throws Exception {
        mockMvc.perform(post("/api/v1/agent/chat/stream")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "message": " "
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("INVALID_ARGUMENT"));
    }
}
