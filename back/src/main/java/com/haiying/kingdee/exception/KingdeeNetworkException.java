package com.haiying.kingdee.exception;

public class KingdeeNetworkException extends AppException {

    public KingdeeNetworkException(String message, Throwable cause) {
        super("KINGDEE_NETWORK_ERROR", message, cause);
    }
}
