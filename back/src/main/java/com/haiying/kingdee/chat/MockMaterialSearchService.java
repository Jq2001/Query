package com.haiying.kingdee.chat;

import com.haiying.kingdee.dto.ChatColumn;
import com.haiying.kingdee.module.FieldDefinition;
import com.haiying.kingdee.module.ModuleDefinition;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
@ConditionalOnProperty(name = "kingdee.mock.enabled", havingValue = "true")
public class MockMaterialSearchService implements MaterialSearchService {

    private final List<Map<String, Object>> materials = createMaterials();

    @Override
    public MaterialSearchResult search(
            ModuleDefinition module,
            MaterialQueryPlan plan,
            int offset
    ) {
        List<Map<String, Object>> matches = new ArrayList<Map<String, Object>>();
        for (Map<String, Object> material : materials) {
            if (matches(material, plan)) {
                matches.add(material);
            }
        }
        int start = Math.min(Math.max(0, offset), matches.size());
        int end = Math.min(start + plan.getLimit(), matches.size());
        List<Map<String, Object>> records = new ArrayList<Map<String, Object>>();
        for (Map<String, Object> source : matches.subList(start, end)) {
            Map<String, Object> record = new LinkedHashMap<String, Object>();
            for (String field : plan.getSelectFields()) {
                record.put(field, source.get(field));
            }
            records.add(record);
        }
        return new MaterialSearchResult(
                columns(module, plan.getSelectFields()),
                records,
                end < matches.size(),
                "MOCK"
        );
    }

    private boolean matches(Map<String, Object> material, MaterialQueryPlan plan) {
        if (plan.getConditions().isEmpty()) {
            return true;
        }
        boolean or = "OR".equals(plan.getLogic());
        for (QueryCondition condition : plan.getConditions()) {
            boolean current = matchesCondition(material.get(condition.getField()), condition);
            if (or && current) {
                return true;
            }
            if (!or && !current) {
                return false;
            }
        }
        return !or;
    }

    private boolean matchesCondition(Object rawActual, QueryCondition condition) {
        String operator = condition.getOperator();
        Object expected = condition.getValue();
        if (rawActual == null) {
            return false;
        }
        if (rawActual instanceof Number || expected instanceof BigDecimal) {
            BigDecimal actualNumber = new BigDecimal(String.valueOf(rawActual));
            if ("BETWEEN".equals(operator)) {
                List<?> range = (List<?>) expected;
                return actualNumber.compareTo((BigDecimal) range.get(0)) >= 0
                        && actualNumber.compareTo((BigDecimal) range.get(1)) <= 0;
            }
            if ("IN".equals(operator)) {
                for (Object item : (List<?>) expected) {
                    if (actualNumber.compareTo((BigDecimal) item) == 0) {
                        return true;
                    }
                }
                return false;
            }
            int comparison = actualNumber.compareTo((BigDecimal) expected);
            return compare(operator, comparison);
        }

        String actual = String.valueOf(rawActual).toLowerCase(Locale.ROOT);
        if ("IN".equals(operator)) {
            for (Object item : (List<?>) expected) {
                if (actual.equals(String.valueOf(item).toLowerCase(Locale.ROOT))) {
                    return true;
                }
            }
            return false;
        }
        String value = String.valueOf(expected).toLowerCase(Locale.ROOT);
        if ("CONTAINS".equals(operator)) {
            return actual.contains(value);
        }
        if ("STARTS_WITH".equals(operator)) {
            return actual.startsWith(value);
        }
        return "NE".equals(operator) ? !actual.equals(value) : actual.equals(value);
    }

    private boolean compare(String operator, int comparison) {
        if ("EQ".equals(operator)) return comparison == 0;
        if ("NE".equals(operator)) return comparison != 0;
        if ("GT".equals(operator)) return comparison > 0;
        if ("GTE".equals(operator)) return comparison >= 0;
        if ("LT".equals(operator)) return comparison < 0;
        return "LTE".equals(operator) && comparison <= 0;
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

    private List<Map<String, Object>> createMaterials() {
        return Arrays.asList(
                material("100101010100001", "X850鲁机树脂光学纤维预浸料", "X850", "CMS-CP-301", "X850", "C"),
                material("100101010100002", "中温固化E40环氧树脂玻璃纤维织物预浸料", "E40", "CMS-CP-324", "E40", "C"),
                material("100101010100003", "LTP220低温快速固化模具预浸料（薄）", "LTP220", "临时规范B", "LTP220", "C"),
                material("100101010100004", "LTP220低温快速固化模具预浸料（厚）", "LTP220", "临时规范B", "LTP220", "C"),
                material("100101010100005", "碳纤维干织物", "GW3052", "Q/WTX 008A-2022", "GW3052", "C"),
                material("100101010100006", "高温固化型预浸料", "HWP-BZ03", "HB 7736-2004", "HWP-BZ03", "C"),
                material("100101010100007", "碳纤维T300级织物预浸料", "T300", "HB6826-33285", "T300", "C"),
                material("100101010100008", "碳纤维T800级单向带预浸料", "T800", "HB6826-30193", "T800", "C")
        );
    }

    private Map<String, Object> material(
            String code,
            String name,
            String specification,
            String standard,
            String brand,
            String status
    ) {
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("FNumber", code);
        result.put("FName", name);
        result.put("FSpecification", specification);
        result.put("F_zjk_gfh", standard);
        result.put("F_zjk_paihao", brand);
        result.put("FDocumentStatus", status);
        result.put("FForbidStatus", "A");
        result.put("FErpClsID", "1");
        result.put("FBaseUnitId.FName", "平方米");
        return result;
    }
}
