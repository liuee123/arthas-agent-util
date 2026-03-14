package com.ls.platform.agent.service;

import com.ls.platform.agent.domain.dto.AgentChatCommand;
import com.ls.platform.agent.domain.entity.AgentReplyEntity;

/**
 * Agent 对话服务接口。
 */
public interface AgentChatService {

    /**
     * 执行一次对话调用并返回 Agent 输出消息。
     *
     * @param command 对话命令 DTO
     * @return 对话结果实体
     */
    AgentReplyEntity chat(AgentChatCommand command);
}
