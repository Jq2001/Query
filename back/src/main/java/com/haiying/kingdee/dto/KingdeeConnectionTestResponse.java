package com.haiying.kingdee.dto;

public class KingdeeConnectionTestResponse {

    private final boolean success;
    private final String message;

    public KingdeeConnectionTestResponse(boolean success, String message) {
        this.success = success;
        this.message = message;
    }

    public boolean isSuccess() {
        return success;
    }

    public String getMessage() {
        return message;
    }
}
