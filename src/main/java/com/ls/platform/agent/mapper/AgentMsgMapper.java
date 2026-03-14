package com.ls.platform.agent.mapper;

import io.agentscope.core.message.Msg;
import io.agentscope.core.message.MsgRole;

/**
 * Agent 消息映射器。
 */
public class AgentMsgMapper {

    /**
     * 将用户输入映射为 Agent 输入消息。
     *
     * @param message 用户输入
     * @param userName 用户名称
     * @return Agent 输入消息
     */
    public static Msg userInput(String message, String userName) {
        return Msg.builder()
                .name(userName)
                .role(MsgRole.USER)
                .textContent(message)
                .build();
    }
}
