package com.haiying.kingdee.service;

import com.haiying.kingdee.dto.RecordResponse;
import com.haiying.kingdee.dto.SuggestionResponse;
import com.haiying.kingdee.exception.KingdeeFieldException;
import com.haiying.kingdee.gateway.KingdeeGateway;
import com.haiying.kingdee.module.FieldDefinition;
import com.haiying.kingdee.module.ModuleDefinition;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
@ConditionalOnProperty(name = "kingdee.mock.enabled", havingValue = "false", matchIfMissing = true)
public class KingdeeQueryService implements QueryService {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(KingdeeQueryService.class);

    private final KingdeeGateway gateway;
    private final FieldCapabilityRegistry capabilityRegistry;
    private final FieldValidationService fieldValidationService;
    private final MaterialCodeNormalizer codeNormalizer;
    private final QueryCache queryCache;
    private final long authenticationCacheMillis;
    private final Object authenticationLock = new Object();
    private final Object fieldValidationLock = new Object();

    private volatile Boolean lastAuthenticationResult;
    private volatile long lastAuthenticationAt;

    public KingdeeQueryService(
            KingdeeGateway gateway,
            FieldCapabilityRegistry capabilityRegistry,
            FieldValidationService fieldValidationService,
            MaterialCodeNormalizer codeNormalizer,
            QueryCache queryCache,
            @Value("${kingdee.health.authentication-cache-seconds:30}")
            long authenticationCacheSeconds
    ) {
        if (authenticationCacheSeconds <= 0) {
            throw new IllegalArgumentException("金蝶鉴权缓存时间必须大于0");
        }
        this.gateway = gateway;
        this.capabilityRegistry = capabilityRegistry;
        this.fieldValidationService = fieldValidationService;
        this.codeNormalizer = codeNormalizer;
        this.queryCache = queryCache;
        this.authenticationCacheMillis = authenticationCacheSeconds * 1000L;
    }

    @Override
    public boolean checkAuthentication() {
        long now = System.currentTimeMillis();
        Boolean cached = lastAuthenticationResult;
        if (cached != null && now - lastAuthenticationAt < authenticationCacheMillis) {
            return cached;
        }

        synchronized (authenticationLock) {
            now = System.currentTimeMillis();
            cached = lastAuthenticationResult;
            if (cached != null && now - lastAuthenticationAt < authenticationCacheMillis) {
                return cached;
            }
            try {
                boolean result = gateway.checkAuthentication();
                lastAuthenticationResult = result;
                lastAuthenticationAt = System.currentTimeMillis();
                return result;
            } catch (RuntimeException exception) {
                lastAuthenticationResult = false;
                lastAuthenticationAt = System.currentTimeMillis();
                throw exception;
            }
        }
    }

    @Override
    public List<SuggestionResponse> suggestions(
            ModuleDefinition module,
            String query,
            int requestedLimit
    ) {
        int limit = Math.max(1, Math.min(requestedLimit, 10));
        String normalizedQuery = query == null ? "" : query.trim();
        String cacheQuery = normalizedQuery.toLowerCase(Locale.ROOT);
        List<SuggestionResponse> cached = queryCache.getSuggestions(
                module.getKey(),
                cacheQuery,
                limit
        );
        if (cached != null) {
            LOGGER.info(
                    "material_suggestions_cache_hit module={} limit={} rowCount={}",
                    module.getKey(),
                    limit,
                    cached.size()
            );
            return cached;
        }

        List<String> fieldKeys = uniqueFields(
                module.getIdField(),
                module.getCodeField(),
                module.getNameField()
        );
        List<List<Object>> rows = gateway.executeBillQuery(
                module,
                fieldKeys,
                FilterExpressionBuilder.contains(module, normalizedQuery),
                limit
        );

        List<SuggestionResponse> result = new ArrayList<SuggestionResponse>();
        for (List<Object> row : rows) {
            result.add(new SuggestionResponse(
                    stringValue(row, 0),
                    stringValue(row, 1),
                    stringValue(row, 2)
            ));
        }
        queryCache.putSuggestions(module.getKey(), cacheQuery, limit, result);
        return result;
    }

    @Override
    public List<RecordResponse> records(ModuleDefinition module, List<String> rawCodes) {
        List<String> codes = codeNormalizer.normalize(rawCodes);
        String capabilityVersion = capabilityRegistry.getCapabilityVersion(module);
        Map<String, RecordResponse> recordsByCode =
                new LinkedHashMap<String, RecordResponse>();
        List<String> missingCodes = new ArrayList<String>();

        for (String code : codes) {
            RecordResponse cached = queryCache.getRecord(
                    module.getKey(),
                    capabilityVersion,
                    code
            );
            if (cached == null) {
                missingCodes.add(code);
            } else {
                recordsByCode.put(code, cached);
            }
        }

        if (!missingCodes.isEmpty()) {
            List<String> fieldKeys = detailFieldKeys(module);
            List<List<Object>> rows;
            String effectiveCapabilityVersion = capabilityVersion;
            try {
                rows = queryMissingRecords(module, missingCodes, fieldKeys);
            } catch (KingdeeFieldException fieldException) {
                synchronized (fieldValidationLock) {
                    String currentVersion = capabilityRegistry.getCapabilityVersion(module);
                    if (capabilityVersion.equals(currentVersion)) {
                        LOGGER.warn(
                                "material_field_validation_triggered module={} fieldCount={} reason=field_query_failed",
                                module.getKey(),
                                fieldKeys.size()
                        );
                        fieldValidationService.validate(module);
                    }
                }
                effectiveCapabilityVersion =
                        capabilityRegistry.getCapabilityVersion(module);
                fieldKeys = detailFieldKeys(module);
                rows = queryMissingRecords(module, missingCodes, fieldKeys);
                LOGGER.info(
                        "material_query_retried module={} fieldCount={} rowCount={}",
                        module.getKey(),
                        fieldKeys.size(),
                        rows.size()
                );
            }
            List<RecordResponse> queried = toRecordResponses(module, fieldKeys, rows);
            for (RecordResponse record : queried) {
                String code = stringValue(record.getFields().get(module.getCodeField()));
                if (!code.isEmpty()) {
                    recordsByCode.put(code, record);
                    queryCache.putRecord(
                            module.getKey(),
                            effectiveCapabilityVersion,
                            code,
                            record
                    );
                }
            }
        }

        List<RecordResponse> result = new ArrayList<RecordResponse>();
        for (String code : codes) {
            RecordResponse record = recordsByCode.get(code);
            if (record != null) {
                result.add(record);
            }
        }
        LOGGER.info(
                "material_records module={} requested={} unique={} cacheHits={} queried={} rowCount={}",
                module.getKey(),
                rawCodes == null ? 0 : rawCodes.size(),
                codes.size(),
                codes.size() - missingCodes.size(),
                missingCodes.size(),
                result.size()
        );
        return result;
    }

    private List<String> detailFieldKeys(ModuleDefinition module) {
        List<String> fieldKeys = new ArrayList<String>();
        fieldKeys.add(module.getIdField());
        for (FieldDefinition field : capabilityRegistry.getQueryableFields(module)) {
            if (!fieldKeys.contains(field.getKey())) {
                fieldKeys.add(field.getKey());
            }
        }
        return fieldKeys;
    }

    private List<List<Object>> queryMissingRecords(
            ModuleDefinition module,
            List<String> missingCodes,
            List<String> fieldKeys
    ) {
        return gateway.executeBillQuery(
                module,
                fieldKeys,
                FilterExpressionBuilder.businessCodes(module, missingCodes),
                missingCodes.size()
        );
    }

    private List<RecordResponse> toRecordResponses(
            ModuleDefinition module,
            List<String> fieldKeys,
            List<List<Object>> rows
    ) {
        List<RecordResponse> result = new ArrayList<RecordResponse>();
        for (List<Object> row : rows) {
            Map<String, Object> fields = new LinkedHashMap<String, Object>();
            for (FieldDefinition field : module.getFields()) {
                fields.put(field.getKey(), null);
            }
            for (int index = 1; index < fieldKeys.size(); index++) {
                fields.put(fieldKeys.get(index), value(row, index));
            }
            result.add(new RecordResponse(stringValue(row, 0), fields));
        }
        return result;
    }

    private List<String> uniqueFields(String... fields) {
        Set<String> unique = new LinkedHashSet<String>();
        for (String field : fields) {
            unique.add(field);
        }
        return new ArrayList<String>(unique);
    }

    private Object value(List<Object> row, int index) {
        return index < row.size() ? row.get(index) : null;
    }

    private String stringValue(List<Object> row, int index) {
        return stringValue(value(row, index));
    }

    private String stringValue(Object value) {
        return value == null ? "" : String.valueOf(value);
    }
}
