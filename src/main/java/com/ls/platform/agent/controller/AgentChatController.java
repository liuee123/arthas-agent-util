package com.ls.platform.agent.controller;

import com.ls.platform.agent.domain.dto.AgentChatCommand;
import com.ls.platform.agent.domain.entity.AgentReplyEntity;
import com.ls.platform.agent.domain.vo.AgentChatRequestVO;
import com.ls.platform.agent.domain.vo.AgentChatResponseVO;
import com.ls.platform.agent.domain.vo.ApiResponse;
import com.ls.platform.agent.exception.ErrorCode;
import com.ls.platform.agent.exception.ValidationException;
import com.ls.platform.agent.service.AgentChatService;
import io.agentscope.core.agent.Agent;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.concurrent.CompletableFuture;

/**
 * 对话控制器。
 */
@RestController
@RequestMapping("/api/v1/agent")
@RequiredArgsConstructor
@ConditionalOnBean(Agent.class)
public class AgentChatController {

    private final AgentChatService chatService;

    /**
     * 处理对话请求并返回统一成功响应。
     *
     * @param request 对话请求参数
     * @return 统一响应体
     */
    @PostMapping("/chat")
    public ApiResponse<AgentChatResponseVO> chat(@Valid @RequestBody AgentChatRequestVO request) {
        if (request == null) {
            throw new ValidationException(ErrorCode.INVALID_ARGUMENT, "请求体不能为空");
        }
        AgentChatCommand command = buildCommand(request);
        AgentReplyEntity entity = chatService.chat(command);
        AgentChatResponseVO response = AgentChatResponseVO.fromEntity(entity);
        return ApiResponse.success(response);
    }

    @PostMapping(value = "/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter chatStream(@Valid @RequestBody AgentChatRequestVO request) {
        if (request == null) {
            throw new ValidationException(ErrorCode.INVALID_ARGUMENT, "请求体不能为空");
        }
        AgentChatCommand command = buildCommand(request);
        SseEmitter emitter = new SseEmitter(0L);
        CompletableFuture.runAsync(() -> {
            try {
                AgentReplyEntity entity = chatService.chat(command);
                AgentChatResponseVO response = AgentChatResponseVO.fromEntity(entity);
                emitter.send(SseEmitter.event().name("message").data(response));
                emitter.complete();
            } catch (Exception exception) {
                emitter.completeWithError(exception);
            }
        });
        return emitter;
    }

    private AgentChatCommand buildCommand(AgentChatRequestVO request) {
        return AgentChatCommand.builder()
                .message(request.getMessage())
                .userName(request.getUserName())
                .build();
    }
}
