package com.ls.platform.agent.domain.dto;

import lombok.Builder;
import lombok.Getter;

/**
 * 对话服务入参 DTO。
 */
@Getter
@Builder
public class AgentChatCommand {

    private final String message;
    private final String userName;
}
