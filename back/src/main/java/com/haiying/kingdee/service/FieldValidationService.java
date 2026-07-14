package com.haiying.kingdee.service;

import com.haiying.kingdee.dto.FieldCapabilitySnapshot;
import com.haiying.kingdee.dto.FieldValidationResponse;
import com.haiying.kingdee.exception.KingdeeFieldException;
import com.haiying.kingdee.gateway.KingdeeGateway;
import com.haiying.kingdee.module.FieldDefinition;
import com.haiying.kingdee.module.ModuleDefinition;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

@Service
@ConditionalOnProperty(name = "kingdee.mock.enabled", havingValue = "false", matchIfMissing = true)
public class FieldValidationService {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(FieldValidationService.class);

    private final KingdeeGateway gateway;
    private final FieldCapabilityRegistry registry;
    private final QueryCache queryCache;

    public FieldValidationService(
            KingdeeGateway gateway,
            FieldCapabilityRegistry registry,
            QueryCache queryCache
    ) {
        this.gateway = gateway;
        this.registry = registry;
        this.queryCache = queryCache;
    }

    public synchronized FieldValidationResponse validate(ModuleDefinition module) {
        AtomicInteger probeCount = new AtomicInteger();
        List<String> configuredFields = configuredFields(module);
        List<String> coreFields = coreFields(module);
        List<String> fullQuery = unique(coreFields, configuredFields);

        try {
            probe(module, fullQuery, probeCount);
            FieldCapabilitySnapshot snapshot = registry.update(
                    module,
                    configuredFields,
                    new ArrayList<String>()
            );
            queryCache.clearAll();
            return new FieldValidationResponse(snapshot, probeCount.get());
        } catch (KingdeeFieldException fullQueryFailure) {
            LOGGER.warn(
                    "field_validation_full_query_failed module={} fieldCount={} fallback=binary_split",
                    module.getKey(),
                    configuredFields.size()
            );
        }

        try {
            probe(module, coreFields, probeCount);
        } catch (KingdeeFieldException exception) {
            throw new KingdeeFieldException(
                    "金蝶核心字段校验失败，请检查内部ID、物料编码和物料名称字段配置",
                    exception
            );
        }

        Set<String> configured = new LinkedHashSet<String>(configuredFields);
        Set<String> valid = new LinkedHashSet<String>();
        Set<String> invalid = new LinkedHashSet<String>();
        for (String core : coreFields) {
            if (configured.contains(core)) {
                valid.add(core);
            }
        }

        List<String> optionalFields = new ArrayList<String>();
        for (String field : configuredFields) {
            if (!coreFields.contains(field)) {
                optionalFields.add(field);
            }
        }
        validateKnownFailingGroup(
                module,
                coreFields,
                optionalFields,
                valid,
                invalid,
                probeCount
        );

        List<String> orderedValid = ordered(configuredFields, valid);
        List<String> orderedInvalid = ordered(configuredFields, invalid);

        try {
            probe(module, unique(coreFields, orderedValid), probeCount);
        } catch (KingdeeFieldException exception) {
            throw new KingdeeFieldException(
                    "字段组合校验失败，无法安全生成可用字段清单，请查看金蝶返回信息",
                    exception
            );
        }

        FieldCapabilitySnapshot snapshot = registry.update(
                module,
                orderedValid,
                orderedInvalid
        );
        queryCache.clearAll();
        LOGGER.info(
                "field_validation_completed module={} validCount={} invalidCount={} probeCount={}",
                module.getKey(),
                orderedValid.size(),
                orderedInvalid.size(),
                probeCount.get()
        );
        return new FieldValidationResponse(snapshot, probeCount.get());
    }

    private void validateKnownFailingGroup(
            ModuleDefinition module,
            List<String> coreFields,
            List<String> group,
            Set<String> valid,
            Set<String> invalid,
            AtomicInteger probeCount
    ) {
        if (group.isEmpty()) {
            return;
        }
        if (group.size() == 1) {
            invalid.add(group.get(0));
            return;
        }

        int middle = group.size() / 2;
        validateGroup(
                module,
                coreFields,
                new ArrayList<String>(group.subList(0, middle)),
                valid,
                invalid,
                probeCount
        );
        validateGroup(
                module,
                coreFields,
                new ArrayList<String>(group.subList(middle, group.size())),
                valid,
                invalid,
                probeCount
        );
    }

    private void validateGroup(
            ModuleDefinition module,
            List<String> coreFields,
            List<String> group,
            Set<String> valid,
            Set<String> invalid,
            AtomicInteger probeCount
    ) {
        try {
            probe(module, unique(coreFields, group), probeCount);
            valid.addAll(group);
        } catch (KingdeeFieldException exception) {
            validateKnownFailingGroup(
                    module,
                    coreFields,
                    group,
                    valid,
                    invalid,
                    probeCount
            );
        }
    }

    private void probe(
            ModuleDefinition module,
            List<String> fieldKeys,
            AtomicInteger probeCount
    ) {
        probeCount.incrementAndGet();
        gateway.executeBillQuery(module, fieldKeys, "", 1);
    }

    private List<String> configuredFields(ModuleDefinition module) {
        List<String> result = new ArrayList<String>();
        for (FieldDefinition field : module.getFields()) {
            if (!result.contains(field.getKey())) {
                result.add(field.getKey());
            }
        }
        return result;
    }

    private List<String> coreFields(ModuleDefinition module) {
        List<String> result = new ArrayList<String>();
        result.add(module.getIdField());
        if (!result.contains(module.getCodeField())) {
            result.add(module.getCodeField());
        }
        if (!result.contains(module.getNameField())) {
            result.add(module.getNameField());
        }
        return result;
    }

    private List<String> unique(List<String> first, List<String> second) {
        Set<String> result = new LinkedHashSet<String>();
        result.addAll(first);
        result.addAll(second);
        return new ArrayList<String>(result);
    }

    private List<String> ordered(List<String> source, Set<String> selected) {
        List<String> result = new ArrayList<String>();
        for (String field : source) {
            if (selected.contains(field)) {
                result.add(field);
            }
        }
        return result;
    }
}
