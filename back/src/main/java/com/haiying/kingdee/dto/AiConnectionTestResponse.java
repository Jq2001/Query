package com.haiying.kingdee.dto;

public class AiConnectionTestResponse {

    private final boolean success;
    private final String model;
    private final String message;

    public AiConnectionTestResponse(boolean success, String model, String message) {
        this.success = success;
        this.model = model;
        this.message = message;
    }

    public boolean isSuccess() {
        return success;
    }

    public String getModel() {
        return model;
    }

    public String getMessage() {
        return message;
    }
}
