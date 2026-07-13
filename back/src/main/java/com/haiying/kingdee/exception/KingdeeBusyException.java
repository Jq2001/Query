package com.haiying.kingdee.exception;

public class KingdeeBusyException extends AppException {

    public KingdeeBusyException(String message) {
        super("KINGDEE_BUSY", message);
    }

    public KingdeeBusyException(String message, Throwable cause) {
        super("KINGDEE_BUSY", message, cause);
    }
}
