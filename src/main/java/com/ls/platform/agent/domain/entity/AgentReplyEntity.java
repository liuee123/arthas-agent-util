package com.ls.platform.agent.domain.entity;

import lombok.Builder;
import lombok.Getter;

/**
 * 对话结果实体。
 */
@Getter
@Builder
public class AgentReplyEntity {

    private final String agentId;
    private final String agentName;
    private final String reply;
    private final String timestamp;
}
