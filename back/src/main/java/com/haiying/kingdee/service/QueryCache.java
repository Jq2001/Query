package com.haiying.kingdee.service;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.haiying.kingdee.dto.RecordResponse;
import com.haiying.kingdee.dto.SuggestionResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Component
public class QueryCache {

    private final Cache<String, List<SuggestionResponse>> suggestions;
    private final Cache<String, RecordResponse> records;

    public QueryCache(
            @Value("${kingdee.cache.suggestion-ttl-seconds:20}") long suggestionTtlSeconds,
            @Value("${kingdee.cache.suggestion-maximum-size:1000}") long suggestionMaximumSize,
            @Value("${kingdee.cache.record-ttl-seconds:0}") long recordTtlSeconds,
            @Value("${kingdee.cache.record-maximum-size:5000}") long recordMaximumSize
    ) {
        this.suggestions = Caffeine.newBuilder()
                .maximumSize(positive(suggestionMaximumSize, "推荐缓存容量"))
                .expireAfterWrite(positive(suggestionTtlSeconds, "推荐缓存时间"), TimeUnit.SECONDS)
                .build();
        if (recordTtlSeconds <= 0) {
            this.records = Caffeine.newBuilder()
                    .maximumSize(0)
                    .build();
        } else {
            this.records = Caffeine.newBuilder()
                    .maximumSize(positive(recordMaximumSize, "物料缓存容量"))
                    .expireAfterWrite(recordTtlSeconds, TimeUnit.SECONDS)
                    .build();
        }
    }

    public List<SuggestionResponse> getSuggestions(
            String moduleKey,
            String query,
            int limit
    ) {
        List<SuggestionResponse> cached = suggestions.getIfPresent(
                suggestionKey(moduleKey, query, limit)
        );
        return cached == null
                ? null
                : new ArrayList<SuggestionResponse>(cached);
    }

    public void putSuggestions(
            String moduleKey,
            String query,
            int limit,
            List<SuggestionResponse> value
    ) {
        suggestions.put(
                suggestionKey(moduleKey, query, limit),
                new ArrayList<SuggestionResponse>(value)
        );
    }

    public RecordResponse getRecord(
            String moduleKey,
            String capabilityVersion,
            String code
    ) {
        RecordResponse cached = records.getIfPresent(
                recordKey(moduleKey, capabilityVersion, code)
        );
        return cached == null
                ? null
                : new RecordResponse(cached.getId(), cached.getFields());
    }

    public void putRecord(
            String moduleKey,
            String capabilityVersion,
            String code,
            RecordResponse value
    ) {
        records.put(
                recordKey(moduleKey, capabilityVersion, code),
                new RecordResponse(value.getId(), value.getFields())
        );
    }

    public void clearAll() {
        suggestions.invalidateAll();
        records.invalidateAll();
    }

    private String suggestionKey(String moduleKey, String query, int limit) {
        return moduleKey + "\u001f" + query + "\u001f" + limit;
    }

    private String recordKey(
            String moduleKey,
            String capabilityVersion,
            String code
    ) {
        return moduleKey + "\u001f" + capabilityVersion + "\u001f" + code;
    }

    private long positive(long value, String name) {
        if (value <= 0) {
            throw new IllegalArgumentException(name + "必须大于0");
        }
        return value;
    }
}
