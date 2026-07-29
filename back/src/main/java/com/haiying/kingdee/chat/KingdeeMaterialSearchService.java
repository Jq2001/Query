package com.haiying.kingdee.chat;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.haiying.kingdee.dto.ChatColumn;
import com.haiying.kingdee.exception.KingdeeFieldException;
import com.haiying.kingdee.gateway.KingdeeGateway;
import com.haiying.kingdee.module.FieldDefinition;
import com.haiying.kingdee.module.ModuleDefinition;
import com.haiying.kingdee.service.FieldCapabilityRegistry;
import com.haiying.kingdee.service.FieldValidationService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@ConditionalOnProperty(name = "kingdee.mock.enabled", havingValue = "false", matchIfMissing = true)
public class KingdeeMaterialSearchService implements MaterialSearchService {

    private final KingdeeGateway gateway;
    private final MaterialFilterCompiler filterCompiler;
    private final FieldCapabilityRegistry capabilityRegistry;
    private final FieldValidationService fieldValidationService;
    private final ObjectMapper objectMapper;
    private final Cache<String, MaterialSearchResult> cache;
    private final Object validationLock = new Object();

    public KingdeeMaterialSearchService(
            KingdeeGateway gateway,
            MaterialFilterCompiler filterCompiler,
            FieldCapabilityRegistry capabilityRegistry,
            FieldValidationService fieldValidationService,
            ObjectMapper objectMapper,
            @Value("${qwen.chat.query-cache-seconds:20}") long cacheSeconds,
            @Value("${qwen.chat.query-cache-maximum-size:500}") long cacheMaximumSize
    ) {
        this.gateway = gateway;
        this.filterCompiler = filterCompiler;
        this.capabilityRegistry = capabilityRegistry;
        this.fieldValidationService = fieldValidationService;
        this.objectMapper = objectMapper;
        this.cache = Caffeine.newBuilder()
                .expireAfterWrite(Duration.ofSeconds(Math.max(1, cacheSeconds)))
                .maximumSize(Math.max(1, cacheMaximumSize))
                .build();
    }

    @Override
    public MaterialSearchResult search(
            ModuleDefinition module,
            MaterialQueryPlan plan,
            int offset
    ) {
        String cacheKey = cacheKey(module, plan, offset);
        MaterialSearchResult cached = cache.getIfPresent(cacheKey);
        if (cached != null) {
            return cached;
        }

        String capabilityVersion = capabilityRegistry.getCapabilityVersion(module);
        ensureQueryable(module, plan);
        MaterialSearchResult result;
        try {
            result = execute(module, plan, offset);
        } catch (KingdeeFieldException exception) {
            synchronized (validationLock) {
                if (capabilityVersion.equals(capabilityRegistry.getCapabilityVersion(module))) {
                    fieldValidationService.validate(module);
                }
            }
            ensureQueryable(module, plan);
            result = execute(module, plan, offset);
        }
        cache.put(cacheKey, result);
        return result;
    }

    private MaterialSearchResult execute(
            ModuleDefinition module,
            MaterialQueryPlan plan,
            int offset
    ) {
        List<String> fields = new ArrayList<String>(plan.getSelectFields());
        int limit = plan.getLimit();
        List<List<Object>> rows = gateway.executeBillQuery(
                module,
                fields,
                filterCompiler.compile(plan, module),
                offset,
                limit + 1
        );
        boolean hasMore = rows.size() > limit;
        if (hasMore) {
            rows = new ArrayList<List<Object>>(rows.subList(0, limit));
        }
        List<Map<String, Object>> records = new ArrayList<Map<String, Object>>();
        for (List<Object> row : rows) {
            Map<String, Object> record = new LinkedHashMap<String, Object>();
            for (int index = 0; index < fields.size(); index++) {
                record.put(fields.get(index), index < row.size() ? row.get(index) : null);
            }
            records.add(record);
        }
        return new MaterialSearchResult(
                columns(module, fields), records, hasMore, "KINGDEE"
        );
    }

    private void ensureQueryable(ModuleDefinition module, MaterialQueryPlan plan) {
        Set<String> queryable = new LinkedHashSet<String>();
        for (FieldDefinition field : capabilityRegistry.getQueryableFields(module)) {
            queryable.add(field.getKey());
        }
        for (String field : plan.getSelectFields()) {
            if (!queryable.contains(field)) {
                throw new IllegalArgumentException("字段当前无法从金蝶查询：" + field);
            }
        }
        for (QueryCondition condition : plan.getConditions()) {
            if (!queryable.contains(condition.getField())) {
                throw new IllegalArgumentException(
                        "查询条件字段当前无法从金蝶查询：" + condition.getField()
                );
            }
        }
    }

    private List<ChatColumn> columns(ModuleDefinition module, List<String> keys) {
        Map<String, FieldDefinition> definitions =
                new LinkedHashMap<String, FieldDefinition>();
        for (FieldDefinition field : module.getFields()) {
            definitions.put(field.getKey(), field);
        }
        List<ChatColumn> result = new ArrayList<ChatColumn>();
        for (String key : keys) {
            FieldDefinition field = definitions.get(key);
            result.add(new ChatColumn(key, field.getLabel(), field.getType()));
        }
        return result;
    }

    private String cacheKey(
            ModuleDefinition module,
            MaterialQueryPlan plan,
            int offset
    ) {
        try {
            return module.getKey() + ":" + offset + ":"
                    + objectMapper.writeValueAsString(plan);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("无法生成自然语言查询缓存键", exception);
        }
    }
}
