package com.ls.platform.agent.domain.vo;

import com.ls.platform.agent.exception.ErrorCode;
import lombok.Getter;

/**
 * 通用 API 响应 VO。
 *
 * @param <T> 业务数据类型
 */
@Getter
public class ApiResponse<T> {

    private final boolean success;
    private final String code;
    private final String message;
    private final T data;

    /**
     * 构造通用响应对象。
     *
     * @param success 是否成功
     * @param code 响应码
     * @param message 响应消息
     * @param data 响应数据
     */
    private ApiResponse(boolean success, String code, String message, T data) {
        this.success = success;
        this.code = code;
        this.message = message;
        this.data = data;
    }

    /**
     * 构建成功响应。
     *
     * @param data 业务数据
     * @param <T> 数据类型
     * @return 成功响应
     */
    public static <T> ApiResponse<T> success(T data) {
        return new ApiResponse<>(true, ErrorCode.SUCCESS.getCode(), ErrorCode.SUCCESS.getDefaultMessage(), data);
    }

    /**
     * 按错误码构建失败响应。
     *
     * @param errorCode 错误码
     * @param message 错误消息
     * @return 失败响应
     */
    public static ApiResponse<Void> failure(ErrorCode errorCode, String message) {
        return new ApiResponse<>(false, errorCode.getCode(), message, null);
    }

    /**
     * 按错误码构建失败响应并使用默认消息。
     *
     * @param errorCode 错误码
     * @return 失败响应
     */
    public static ApiResponse<Void> failure(ErrorCode errorCode) {
        return failure(errorCode, errorCode.getDefaultMessage());
    }
}
