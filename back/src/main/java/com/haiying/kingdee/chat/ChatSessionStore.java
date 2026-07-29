package com.haiying.kingdee.chat;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.UUID;

@Component
public class ChatSessionStore {

    private final Cache<String, ChatSession> sessions;

    public ChatSessionStore(
            @Value("${qwen.chat.session-expire-minutes:30}") long expireMinutes,
            @Value("${qwen.chat.session-maximum-size:1000}") long maximumSize
    ) {
        if (expireMinutes <= 0 || maximumSize <= 0) {
            throw new IllegalArgumentException("聊天会话缓存配置必须大于0");
        }
        this.sessions = Caffeine.newBuilder()
                .expireAfterAccess(Duration.ofMinutes(expireMinutes))
                .maximumSize(maximumSize)
                .build();
    }

    public ChatSession getOrCreate(String rawConversationId) {
        String id = normalizeId(rawConversationId);
        ChatSession existing = sessions.getIfPresent(id);
        if (existing != null) {
            return existing;
        }
        ChatSession created = new ChatSession(id);
        sessions.put(id, created);
        return created;
    }

    public void remove(String conversationId) {
        if (conversationId == null || conversationId.trim().isEmpty()) {
            return;
        }
        sessions.invalidate(normalizeExistingId(conversationId));
    }

    private String normalizeId(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return UUID.randomUUID().toString();
        }
        return normalizeExistingId(raw);
    }

    private String normalizeExistingId(String raw) {
        try {
            return UUID.fromString(raw.trim()).toString();
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("会话标识格式不正确");
        }
    }
}
