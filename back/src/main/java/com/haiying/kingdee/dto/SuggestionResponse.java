package com.haiying.kingdee.dto;

public class SuggestionResponse {

    private final String id;
    private final String code;
    private final String name;

    public SuggestionResponse(String id, String code, String name) {
        this.id = id;
        this.code = code;
        this.name = name;
    }

    public String getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }
}
