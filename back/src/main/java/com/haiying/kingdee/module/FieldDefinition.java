package com.haiying.kingdee.module;

public class FieldDefinition {

    private final String key;
    private final String label;
    private final String type;
    private final boolean table;

    public FieldDefinition(String key, String label, String type, boolean table) {
        this.key = key;
        this.label = label;
        this.type = type;
        this.table = table;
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

    public boolean isTable() {
        return table;
    }
}
