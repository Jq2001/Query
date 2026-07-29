package com.haiying.kingdee.dto;

public class ChatColumn {

    private final String key;
    private final String label;
    private final String type;

    public ChatColumn(String key, String label, String type) {
        this.key = key;
        this.label = label;
        this.type = type;
    }

    public String getKey() {
        return key;
    }

    public String getLabel() {
        return label;
    }

    public String getType() {
        return type;
    }
}
