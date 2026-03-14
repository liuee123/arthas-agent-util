package com.ls.platform.agent.config;

import com.ls.platform.agent.domain.vo.ApiResponse;
import com.ls.platform.agent.exception.AgentException;
import com.ls.platform.agent.exception.BizException;
import com.ls.platform.agent.exception.ErrorCode;
import com.ls.platform.agent.exception.ValidationException;
import io.agentscope.core.exception.CompositeAgentException;
import io.agentscope.core.model.ModelException;
import io.agentscope.core.tool.ToolSuspendException;
import jakarta.validation.ConstraintViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Optional;

/**
 * 全局异常映射处理器。
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * 处理 JSON 请求参数校验异常。
     *
     * @param exception 参数校验异常
     * @return 统一失败响应
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleMethodArgumentNotValid(MethodArgumentNotValidException exception) {
        String message = Optional.ofNullable(exception.getBindingResult().getFieldError())
                .map(fieldError -> fieldError.getField() + ": " + fieldError.getDefaultMessage())
                .orElse(ErrorCode.INVALID_ARGUMENT.getDefaultMessage());
        return ResponseEntity.badRequest().body(ApiResponse.failure(ErrorCode.INVALID_ARGUMENT, message));
    }

    /**
     * 处理 query/path 参数绑定异常。
     *
     * @param exception 参数绑定异常
     * @return 统一失败响应
     */
    @ExceptionHandler(BindException.class)
    public ResponseEntity<ApiResponse<Void>> handleBindException(BindException exception) {
        String message = Optional.ofNullable(exception.getFieldError())
                .map(fieldError -> fieldError.getField() + ": " + fieldError.getDefaultMessage())
                .orElse("请求参数绑定失败");
        return ResponseEntity.badRequest().body(ApiResponse.failure(ErrorCode.INVALID_ARGUMENT, message));
    }

    /**
     * 处理约束校验异常。
     *
     * @param exception 约束校验异常
     * @return 统一失败响应
     */
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiResponse<Void>> handleConstraintViolation(ConstraintViolationException exception) {
        String message = Optional.ofNullable(exception.getConstraintViolations())
                .flatMap(violations -> violations.stream().findFirst())
                .map(violation -> violation.getPropertyPath() + ": " + violation.getMessage())
                .orElse("请求参数校验失败");
        return ResponseEntity.badRequest().body(ApiResponse.failure(ErrorCode.INVALID_ARGUMENT, message));
    }

    /**
     * 处理 AgentScope 框架执行异常。
     *
     * @param exception 框架异常
     * @return 统一失败响应
     */
    @ExceptionHandler({ModelException.class, ToolSuspendException.class, CompositeAgentException.class})
    public ResponseEntity<ApiResponse<Void>> handleAgentFrameworkException(RuntimeException exception) {
        return ResponseEntity.status(ErrorCode.AGENT_EXECUTION_FAILED.getHttpStatus())
                .body(ApiResponse.failure(ErrorCode.AGENT_EXECUTION_FAILED, exception.getMessage()));
    }

    /**
     * 处理控制器层异常。
     *
     * @param exception 控制器层异常
     * @return 统一失败响应
     */
    @ExceptionHandler(ValidationException.class)
    public ResponseEntity<ApiResponse<Void>> handleValidationException(ValidationException exception) {
        return ResponseEntity.status(exception.getErrorCode().getHttpStatus())
                .body(ApiResponse.failure(exception.getErrorCode(), exception.getMessage()));
    }

    /**
     * 处理服务层异常。
     *
     * @param exception 服务层异常
     * @return 统一失败响应
     */
    @ExceptionHandler(AgentException.class)
    public ResponseEntity<ApiResponse<Void>> handleAgentException(AgentException exception) {
        return ResponseEntity.status(exception.getErrorCode().getHttpStatus())
                .body(ApiResponse.failure(exception.getErrorCode(), exception.getMessage()));
    }

    /**
     * 处理集成层异常。
     *
     * @param exception 集成层异常
     * @return 统一失败响应
     */
    @ExceptionHandler(BizException.class)
    public ResponseEntity<ApiResponse<Void>> handleBizException(BizException exception) {
        return ResponseEntity.status(exception.getErrorCode().getHttpStatus())
                .body(ApiResponse.failure(exception.getErrorCode(), exception.getMessage()));
    }

    /**
     * 处理业务参数异常。
     *
     * @param exception 参数异常
     * @return 统一失败响应
     */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiResponse<Void>> handleIllegalArgumentException(IllegalArgumentException exception) {
        return ResponseEntity.status(ErrorCode.INVALID_ARGUMENT.getHttpStatus())
                .body(ApiResponse.failure(ErrorCode.INVALID_ARGUMENT, exception.getMessage()));
    }

    /**
     * 处理兜底异常。
     *
     * @param exception 未知异常
     * @return 统一失败响应
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleException(Exception exception) {
        return ResponseEntity.status(ErrorCode.INTERNAL_SERVER_ERROR.getHttpStatus())
                .body(ApiResponse.failure(ErrorCode.INTERNAL_SERVER_ERROR));
    }
}
