package com.ls.platform.agent.domain.vo;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 对话请求 VO。
 */
@Data
public class AgentChatRequestVO {

    @NotBlank(message = "message 不能为空")
    private String message;

    private String userName = "user";
}
