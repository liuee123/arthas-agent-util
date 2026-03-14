package com.ls.platform.agent.domain.vo;

import com.ls.platform.agent.domain.entity.AgentReplyEntity;
import lombok.Builder;
import lombok.Getter;

/**
 * 对话响应 VO。
 */
@Getter
@Builder
public class AgentChatResponseVO {

    private String agentId;
    private String agentName;
    private String reply;
    private String timestamp;

    /**
     * 从领域实体构建响应 VO。
     *
     * @param entity 对话结果实体
     * @return 对外响应 VO
     */
    public static AgentChatResponseVO fromEntity(AgentReplyEntity entity) {
        return AgentChatResponseVO.builder()
                .agentId(entity.getAgentId())
                .agentName(entity.getAgentName())
                .reply(entity.getReply())
                .timestamp(entity.getTimestamp())
                .build();
    }
}
