package com.haiying.kingdee.exception;

public class KingdeeFieldException extends AppException {

    public KingdeeFieldException(String message, Throwable cause) {
        super("KINGDEE_FIELD_ERROR", message, cause);
    }
}
