package com.haiying.kingdee.chat;

import com.haiying.kingdee.module.FieldDefinition;
import com.haiying.kingdee.module.ModuleDefinition;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Component
public class MaterialQueryPlanValidator {

    public static final int MAX_CONDITIONS = 8;
    public static final int MAX_LIMIT = 50;

    private static final List<String> DEFAULT_FIELDS = Arrays.asList(
            "FNumber", "FName", "F_zjk_paihao", "F_zjk_gfh", "FDocumentStatus"
    );

    private final MaterialValueNormalizer valueNormalizer;

    public MaterialQueryPlanValidator(MaterialValueNormalizer valueNormalizer) {
        this.valueNormalizer = valueNormalizer;
    }

    public MaterialQueryPlan validate(
            MaterialQueryPlan raw,
            ModuleDefinition module
    ) {
        if (raw == null) {
            throw new IllegalArgumentException("大模型未生成查询计划");
        }

        String action = upper(raw.getAction(), "SEARCH");
        String clarification = trim(raw.getClarificationQuestion());
        if ("CLARIFY".equals(action) || !clarification.isEmpty()) {
            MaterialQueryPlan result = new MaterialQueryPlan();
            result.setAction("CLARIFY");
            result.setClarificationQuestion(
                    clarification.isEmpty()
                            ? "请补充要查询的物料条件。"
                            : clarification
            );
            return result;
        }
        if (!"SEARCH".equals(action)) {
            throw new IllegalArgumentException("暂不支持该查询动作：" + action);
        }

        Map<String, FieldDefinition> fields = fieldMap(module);
        MaterialQueryPlan result = new MaterialQueryPlan();
        result.setAction("SEARCH");
        String logic = upper(raw.getLogic(), "AND");
        if (!"AND".equals(logic) && !"OR".equals(logic)) {
            throw new IllegalArgumentException("查询条件逻辑只能是 AND 或 OR");
        }
        result.setLogic(logic);

        List<QueryCondition> rawConditions = raw.getConditions() == null
                ? new ArrayList<QueryCondition>() : raw.getConditions();
        if (rawConditions.size() > MAX_CONDITIONS) {
            throw new IllegalArgumentException("一次查询最多支持8个条件");
        }
        List<QueryCondition> conditions = new ArrayList<QueryCondition>();
        for (QueryCondition rawCondition : rawConditions) {
            conditions.add(validateCondition(rawCondition, fields));
        }
        result.setConditions(conditions);
        result.setSelectFields(selectFields(raw.getSelectFields(), fields));
        int requested = raw.getLimit() == null ? MAX_LIMIT : raw.getLimit();
        result.setLimit(Math.max(1, Math.min(requested, MAX_LIMIT)));
        return result;
    }

    private QueryCondition validateCondition(
            QueryCondition raw,
            Map<String, FieldDefinition> fields
    ) {
        if (raw == null) {
            throw new IllegalArgumentException("查询条件不能为空");
        }
        FieldDefinition field = findField(raw.getField(), fields);
        String operator = upper(raw.getOperator(), "EQ");
        Set<String> allowed = allowedOperators(field);
        if (!allowed.contains(operator)) {
            throw new IllegalArgumentException(
                    field.getLabel() + "不支持运算符：" + operator
            );
        }

        Object value;
        if ("IN".equals(operator) || "BETWEEN".equals(operator)) {
            if (!(raw.getValue() instanceof Collection)) {
                throw new IllegalArgumentException(operator + " 查询值必须是数组");
            }
            List<Object> normalized = new ArrayList<Object>();
            for (Object item : (Collection<?>) raw.getValue()) {
                normalized.add(valueNormalizer.normalize(field, item));
            }
            if (normalized.isEmpty() || ("BETWEEN".equals(operator) && normalized.size() != 2)) {
                throw new IllegalArgumentException(
                        "BETWEEN".equals(operator)
                                ? "BETWEEN 必须提供两个查询值"
                                : "IN 至少需要一个查询值"
                );
            }
            if (normalized.size() > 20) {
                throw new IllegalArgumentException("IN 一次最多支持20个查询值");
            }
            value = normalized;
        } else {
            value = valueNormalizer.normalize(field, raw.getValue());
        }
        return new QueryCondition(field.getKey(), operator, value);
    }

    private List<String> selectFields(
            List<String> rawFields,
            Map<String, FieldDefinition> fields
    ) {
        List<String> requested = rawFields == null || rawFields.isEmpty()
                ? DEFAULT_FIELDS : rawFields;
        LinkedHashSet<String> result = new LinkedHashSet<String>();
        result.add(findField("FNumber", fields).getKey());
        result.add(findField("FName", fields).getKey());
        for (String requestedField : requested) {
            result.add(findField(requestedField, fields).getKey());
        }
        return new ArrayList<String>(result);
    }

    private FieldDefinition findField(
            String rawKey,
            Map<String, FieldDefinition> fields
    ) {
        String key = trim(rawKey).toLowerCase(Locale.ROOT);
        FieldDefinition field = fields.get(key);
        if (field == null) {
            throw new IllegalArgumentException("不允许查询字段：" + trim(rawKey));
        }
        return field;
    }

    private Map<String, FieldDefinition> fieldMap(ModuleDefinition module) {
        Map<String, FieldDefinition> result =
                new LinkedHashMap<String, FieldDefinition>();
        for (FieldDefinition field : module.getFields()) {
            result.put(field.getKey().toLowerCase(Locale.ROOT), field);
        }
        return result;
    }

    private Set<String> allowedOperators(FieldDefinition field) {
        if ("number".equals(field.getType())) {
            return new LinkedHashSet<String>(Arrays.asList(
                    "EQ", "NE", "GT", "GTE", "LT", "LTE", "BETWEEN", "IN"
            ));
        }
        return new LinkedHashSet<String>(Arrays.asList(
                "EQ", "NE", "CONTAINS", "STARTS_WITH", "IN"
        ));
    }

    private String upper(String value, String fallback) {
        String result = trim(value);
        return result.isEmpty() ? fallback : result.toUpperCase(Locale.ROOT);
    }

    private String trim(String value) {
        return value == null ? "" : value.trim();
    }
}
