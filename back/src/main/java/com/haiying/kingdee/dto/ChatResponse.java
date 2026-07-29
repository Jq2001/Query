package com.haiying.kingdee.dto;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ChatResponse {

    private final String conversationId;
    private final String status;
    private final String assistantMessage;
    private final List<ChatColumn> columns;
    private final List<Map<String, Object>> records;
    private final int returnedCount;
    private final boolean hasMore;
    private final String source;

    public ChatResponse(
            String conversationId,
            String status,
            String assistantMessage,
            List<ChatColumn> columns,
            List<Map<String, Object>> records,
            boolean hasMore,
            String source
    ) {
        this.conversationId = conversationId;
        this.status = status;
        this.assistantMessage = assistantMessage;
        this.columns = new ArrayList<ChatColumn>(columns);
        this.records = copyRecords(records);
        this.returnedCount = records.size();
        this.hasMore = hasMore;
        this.source = source;
    }

    public static ChatResponse clarification(
            String conversationId,
            String message
    ) {
        return new ChatResponse(
                conversationId,
                "CLARIFICATION",
                message,
                new ArrayList<ChatColumn>(),
                new ArrayList<Map<String, Object>>(),
                false,
                "NONE"
        );
    }

    public String getConversationId() {
        return conversationId;
    }

    public String getStatus() {
        return status;
    }

    public String getAssistantMessage() {
        return assistantMessage;
    }

    public List<ChatColumn> getColumns() {
        return columns;
    }

    public List<Map<String, Object>> getRecords() {
        return records;
    }

    public int getReturnedCount() {
        return returnedCount;
    }

    public boolean isHasMore() {
        return hasMore;
    }

    public String getSource() {
        return source;
    }

    private List<Map<String, Object>> copyRecords(
            List<Map<String, Object>> source
    ) {
        List<Map<String, Object>> result =
                new ArrayList<Map<String, Object>>();
        for (Map<String, Object> row : source) {
            result.add(new LinkedHashMap<String, Object>(row));
        }
        return result;
    }
}
