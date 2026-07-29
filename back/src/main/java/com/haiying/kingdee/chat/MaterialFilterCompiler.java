package com.haiying.kingdee.chat;

import com.haiying.kingdee.module.FieldDefinition;
import com.haiying.kingdee.module.ModuleDefinition;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class MaterialFilterCompiler {

    public String compile(MaterialQueryPlan plan, ModuleDefinition module) {
        if (plan.getConditions() == null || plan.getConditions().isEmpty()) {
            return "";
        }
        Map<String, FieldDefinition> fields = fields(module);
        List<String> expressions = new ArrayList<String>();
        for (QueryCondition condition : plan.getConditions()) {
            FieldDefinition field = fields.get(condition.getField());
            if (field == null) {
                throw new IllegalArgumentException(
                        "查询计划包含未配置字段：" + condition.getField()
                );
            }
            expressions.add(expression(condition, field));
        }
        String separator = "OR".equals(plan.getLogic()) ? " OR " : " AND ";
        StringBuilder result = new StringBuilder();
        for (String expression : expressions) {
            if (result.length() > 0) {
                result.append(separator);
            }
            result.append("(").append(expression).append(")");
        }
        return result.toString();
    }

    private String expression(QueryCondition condition, FieldDefinition field) {
        String key = field.getKey();
        String operator = condition.getOperator();
        if ("EQ".equals(operator)) {
            return key + " = " + literal(condition.getValue(), field);
        }
        if ("NE".equals(operator)) {
            return key + " <> " + literal(condition.getValue(), field);
        }
        if ("GT".equals(operator)) {
            return key + " > " + literal(condition.getValue(), field);
        }
        if ("GTE".equals(operator)) {
            return key + " >= " + literal(condition.getValue(), field);
        }
        if ("LT".equals(operator)) {
            return key + " < " + literal(condition.getValue(), field);
        }
        if ("LTE".equals(operator)) {
            return key + " <= " + literal(condition.getValue(), field);
        }
        if ("CONTAINS".equals(operator)) {
            return key + " LIKE '%" + likeValue(condition.getValue()) + "%'";
        }
        if ("STARTS_WITH".equals(operator)) {
            return key + " LIKE '" + likeValue(condition.getValue()) + "%'";
        }
        if ("IN".equals(operator)) {
            return key + " IN (" + listLiterals(condition.getValue(), field) + ")";
        }
        if ("BETWEEN".equals(operator)) {
            List<?> values = (List<?>) condition.getValue();
            return key + " BETWEEN " + literal(values.get(0), field)
                    + " AND " + literal(values.get(1), field);
        }
        throw new IllegalArgumentException("不支持查询运算符：" + operator);
    }

    private String listLiterals(Object raw, FieldDefinition field) {
        List<?> values = (List<?>) raw;
        StringBuilder result = new StringBuilder();
        for (Object value : values) {
            if (result.length() > 0) {
                result.append(",");
            }
            result.append(literal(value, field));
        }
        return result.toString();
    }

    private String literal(Object value, FieldDefinition field) {
        if ("number".equals(field.getType())) {
            return ((BigDecimal) value).stripTrailingZeros().toPlainString();
        }
        return "'" + escape(String.valueOf(value)) + "'";
    }

    private String likeValue(Object value) {
        return escape(String.valueOf(value))
                .replace("%", "")
                .replace("_", "")
                .replace("[", "")
                .replace("]", "");
    }

    private String escape(String value) {
        return value.replace("'", "''");
    }

    private Map<String, FieldDefinition> fields(ModuleDefinition module) {
        Map<String, FieldDefinition> result =
                new LinkedHashMap<String, FieldDefinition>();
        for (FieldDefinition field : module.getFields()) {
            result.put(field.getKey(), field);
        }
        return result;
    }
}
