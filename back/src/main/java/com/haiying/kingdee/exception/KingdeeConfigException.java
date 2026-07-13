package com.haiying.kingdee.exception;

public class KingdeeConfigException extends AppException {

    public KingdeeConfigException(String message) {
        super("KINGDEE_CONFIG_ERROR", message);
    }

    public KingdeeConfigException(String message, Throwable cause) {
        super("KINGDEE_CONFIG_ERROR", message, cause);
    }
}
