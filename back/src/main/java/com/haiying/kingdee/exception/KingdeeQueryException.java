package com.haiying.kingdee.exception;

public class KingdeeQueryException extends AppException {

    public KingdeeQueryException(String message, Throwable cause) {
        super("KINGDEE_QUERY_FAILED", message, cause);
    }
}
