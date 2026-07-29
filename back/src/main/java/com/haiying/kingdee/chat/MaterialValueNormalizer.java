package com.haiying.kingdee.chat;

import com.haiying.kingdee.module.FieldDefinition;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

@Component
public class MaterialValueNormalizer {

    private static final Map<String, Map<String, String>> ENUMS = createEnums();

    public Object normalize(FieldDefinition field, Object rawValue) {
        if (rawValue == null) {
            throw new IllegalArgumentException(field.getLabel() + "的查询值不能为空");
        }
        String type = field.getType();
        if ("number".equals(type)) {
            try {
                return new BigDecimal(String.valueOf(rawValue).trim());
            } catch (NumberFormatException exception) {
                throw new IllegalArgumentException(field.getLabel() + "必须是数字");
            }
        }

        String value = String.valueOf(rawValue).trim();
        if (value.isEmpty()) {
            throw new IllegalArgumentException(field.getLabel() + "的查询值不能为空");
        }
        if (value.length() > 200) {
            throw new IllegalArgumentException(field.getLabel() + "的查询值不能超过200个字符");
        }

        Map<String, String> mapping = ENUMS.get(type);
        if (mapping == null) {
            return value;
        }
        String normalized = mapping.get(value.toLowerCase(Locale.ROOT));
        if (normalized == null) {
            throw new IllegalArgumentException(
                    field.getLabel() + "不支持查询值：" + value
            );
        }
        return normalized;
    }

    private static Map<String, Map<String, String>> createEnums() {
        Map<String, Map<String, String>> result =
                new LinkedHashMap<String, Map<String, String>>();
        result.put("status", map(
                "A", "A", "创建", "A",
                "B", "B", "审核中", "B",
                "C", "C", "已审核", "C",
                "D", "D", "重新审核", "D",
                "Z", "Z", "暂存", "Z"
        ));
        result.put("forbidStatus", map(
                "A", "A", "否", "A", "未禁用", "A",
                "B", "B", "是", "B", "已禁用", "B"
        ));
        result.put("erpClass", map(
                "1", "1", "外购", "1", "2", "2", "自制", "2",
                "3", "3", "委外", "3", "4", "4", "特征", "4",
                "5", "5", "虚拟", "5", "6", "6", "服务", "6",
                "7", "7", "一次性", "7"
        ));
        result.put("planningStrategy", map(
                "1", "1", "MRP", "1", "2", "2", "MPS", "2",
                "3", "3", "无", "3"
        ));
        result.put("planMode", map(
                "0", "0", "MTS", "0", "1", "1", "MTO", "1",
                "2", "2", "IHT", "2"
        ));
        result.put("orderPolicy", map(
                "0", "0", "LFL", "0", "LFL(批对批)", "0",
                "1", "1", "FOQ", "1", "FOQ(固定批量)", "1",
                "2", "2", "POQ", "2", "POQ(期间订货)", "2",
                "3", "3", "ROP", "3", "ROP(再订货点)", "3"
        ));
        result.put("boolean", map(
                "Y", "Y", "是", "Y", "true", "Y", "1", "Y",
                "N", "N", "否", "N", "false", "N", "0", "N"
        ));
        return result;
    }

    private static Map<String, String> map(String... pairs) {
        Map<String, String> result = new LinkedHashMap<String, String>();
        for (int index = 0; index < pairs.length; index += 2) {
            result.put(pairs[index].toLowerCase(Locale.ROOT), pairs[index + 1]);
        }
        return result;
    }
}
