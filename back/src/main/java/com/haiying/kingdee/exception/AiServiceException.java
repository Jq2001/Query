package com.haiying.kingdee.exception;

public class AiServiceException extends AppException {

    public AiServiceException(String message) {
        super("AI_SERVICE_ERROR", message);
    }

    public AiServiceException(String message, Throwable cause) {
        super("AI_SERVICE_ERROR", message, cause);
    }

    public AiServiceException(String code, String message) {
        super(code, message);
    }

    public AiServiceException(String code, String message, Throwable cause) {
        super(code, message, cause);
    }
}
