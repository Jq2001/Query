package com.haiying.kingdee.dto;

import java.util.LinkedHashMap;
import java.util.Map;

public class RecordResponse {

    private final String id;
    private final Map<String, Object> fields;

    public RecordResponse(String id, Map<String, Object> fields) {
        this.id = id;
        this.fields = new LinkedHashMap<String, Object>(fields);
    }

    public String getId() {
        return id;
    }

    public Map<String, Object> getFields() {
        return fields;
    }
}
