package com.haiying.kingdee.chat;

import com.haiying.kingdee.dto.ChatColumn;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class MaterialSearchResult {

    private final List<ChatColumn> columns;
    private final List<Map<String, Object>> records;
    private final boolean hasMore;
    private final String source;

    public MaterialSearchResult(
            List<ChatColumn> columns,
            List<Map<String, Object>> records,
            boolean hasMore,
            String source
    ) {
        this.columns = new ArrayList<ChatColumn>(columns);
        this.records = new ArrayList<Map<String, Object>>();
        for (Map<String, Object> record : records) {
            this.records.add(new LinkedHashMap<String, Object>(record));
        }
        this.hasMore = hasMore;
        this.source = source;
    }

    public List<ChatColumn> getColumns() {
        return columns;
    }

    public List<Map<String, Object>> getRecords() {
        return records;
    }

    public boolean isHasMore() {
        return hasMore;
    }

    public String getSource() {
        return source;
    }
}
