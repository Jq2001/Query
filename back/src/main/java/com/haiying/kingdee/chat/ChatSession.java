package com.haiying.kingdee.chat;

class ChatSession {

    private final String id;
    private MaterialQueryPlan lastPlan;
    private int nextOffset;
    private boolean hasMore;

    ChatSession(String id) {
        this.id = id;
    }

    String getId() {
        return id;
    }

    MaterialQueryPlan getLastPlan() {
        return lastPlan == null ? null : lastPlan.copy();
    }

    int getNextOffset() {
        return nextOffset;
    }

    boolean isHasMore() {
        return hasMore;
    }

    void update(MaterialQueryPlan plan, int nextOffset, boolean hasMore) {
        this.lastPlan = plan.copy();
        this.nextOffset = nextOffset;
        this.hasMore = hasMore;
    }
}
