package com.haiying.kingdee.exception;

public class KingdeeAuthException extends AppException {

    public KingdeeAuthException(String message, Throwable cause) {
        super("KINGDEE_AUTH_FAILED", message, cause);
    }
}
