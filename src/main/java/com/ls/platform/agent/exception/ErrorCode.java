package com.ls.platform.agent.exception;

/**
 * 统一错误码定义。
 */
public enum ErrorCode {
    SUCCESS("SUCCESS", "ok", 200),
    INVALID_ARGUMENT("INVALID_ARGUMENT", "请求参数不合法", 400),
    AGENT_EXECUTION_FAILED("AGENT_EXECUTION_FAILED", "Agent 执行失败", 502),
    SERVICE_ERROR("SERVICE_ERROR", "服务处理异常", 500),
    INTERNAL_SERVER_ERROR("INTERNAL_SERVER_ERROR", "系统内部错误", 500);

    private final String code;
    private final String defaultMessage;
    private final int httpStatus;

    /**
     * 通过编码与默认消息构造错误码枚举。
     *
     * @param code 错误编码
     * @param defaultMessage 默认消息
     */
    ErrorCode(String code, String defaultMessage, int httpStatus) {
        this.code = code;
        this.defaultMessage = defaultMessage;
        this.httpStatus = httpStatus;
    }

    /**
     * 获取错误编码。
     *
     * @return 错误编码
     */
    public String getCode() {
        return code;
    }

    /**
     * 获取默认错误消息。
     *
     * @return 默认消息
     */
    public String getDefaultMessage() {
        return defaultMessage;
    }

    public int getHttpStatus() {
        return httpStatus;
    }
}
