package com.haiying.kingdee.web;

import com.haiying.kingdee.dto.ApiError;
import com.haiying.kingdee.exception.AppException;
import com.haiying.kingdee.exception.AiServiceException;
import com.haiying.kingdee.exception.KingdeeAuthException;
import com.haiying.kingdee.exception.KingdeeBusyException;
import com.haiying.kingdee.exception.KingdeeConfigException;
import com.haiying.kingdee.exception.KingdeeFieldException;
import com.haiying.kingdee.exception.KingdeeNetworkException;
import com.haiying.kingdee.exception.KingdeeQueryException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import javax.validation.ConstraintViolationException;

@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler({
            IllegalArgumentException.class,
            ConstraintViolationException.class,
            MethodArgumentNotValidException.class
    })
    public ResponseEntity<ApiError> badRequest(Exception exception) {
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(new ApiError("BAD_REQUEST", readableMessage(exception)));
    }

    @ExceptionHandler(KingdeeConfigException.class)
    public ResponseEntity<ApiError> kingdeeConfig(KingdeeConfigException exception) {
        LOGGER.error("kingdee_config_error message={}", exception.getMessage(), exception);
        return error(HttpStatus.INTERNAL_SERVER_ERROR, exception);
    }

    @ExceptionHandler(KingdeeAuthException.class)
    public ResponseEntity<ApiError> kingdeeAuth(KingdeeAuthException exception) {
        LOGGER.warn("kingdee_auth_error message={}", exception.getMessage());
        return error(HttpStatus.BAD_GATEWAY, exception);
    }

    @ExceptionHandler(KingdeeNetworkException.class)
    public ResponseEntity<ApiError> kingdeeNetwork(KingdeeNetworkException exception) {
        LOGGER.warn("kingdee_network_error message={}", exception.getMessage());
        return error(HttpStatus.BAD_GATEWAY, exception);
    }

    @ExceptionHandler(KingdeeBusyException.class)
    public ResponseEntity<ApiError> kingdeeBusy(KingdeeBusyException exception) {
        LOGGER.warn("kingdee_busy message={}", exception.getMessage());
        return error(HttpStatus.SERVICE_UNAVAILABLE, exception);
    }

    @ExceptionHandler(KingdeeFieldException.class)
    public ResponseEntity<ApiError> kingdeeField(KingdeeFieldException exception) {
        LOGGER.warn("kingdee_field_error message={}", exception.getMessage());
        return error(HttpStatus.BAD_GATEWAY, exception);
    }

    @ExceptionHandler(KingdeeQueryException.class)
    public ResponseEntity<ApiError> kingdeeQuery(KingdeeQueryException exception) {
        LOGGER.warn("kingdee_query_error message={}", exception.getMessage());
        return error(HttpStatus.BAD_GATEWAY, exception);
    }

    @ExceptionHandler(AiServiceException.class)
    public ResponseEntity<ApiError> aiService(AiServiceException exception) {
        LOGGER.warn("ai_service_error code={} message={}", exception.getCode(), exception.getMessage());
        return error(HttpStatus.BAD_GATEWAY, exception);
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ApiError> upstreamFailure(IllegalStateException exception) {
        LOGGER.warn("upstream_failure message={}", exception.getMessage());
        return ResponseEntity
                .status(HttpStatus.BAD_GATEWAY)
                .body(new ApiError("UPSTREAM_FAILED", readableMessage(exception)));
    }

    private ResponseEntity<ApiError> error(HttpStatus status, AppException exception) {
        return ResponseEntity
                .status(status)
                .body(new ApiError(exception.getCode(), exception.getMessage()));
    }

    private String readableMessage(Exception exception) {
        if (exception instanceof MethodArgumentNotValidException) {
            MethodArgumentNotValidException validation =
                    (MethodArgumentNotValidException) exception;
            if (validation.getBindingResult().getFieldError() != null) {
                return validation.getBindingResult().getFieldError().getDefaultMessage();
            }
        }

        String message = exception.getMessage();
        return message == null || message.trim().isEmpty()
                ? "请求处理失败"
                : message;
    }
}
