package com.ls.platform.agent.exception;

public class AgentException extends BizException {

    public AgentException(ErrorCode errorCode, String message) {
        super(errorCode, message);
    }

    public AgentException(ErrorCode errorCode, String message, Throwable cause) {
        super(errorCode, message, cause);
    }
}
