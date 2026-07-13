package com.haiying.kingdee.service;

import com.haiying.kingdee.module.ModuleDefinition;

import java.util.List;

public final class FilterExpressionBuilder {

    private FilterExpressionBuilder() {
    }

    public static String contains(ModuleDefinition module, String rawQuery) {
        String value = sanitize(rawQuery);
        return "(" + module.getCodeField() + " LIKE '%" + value + "%' OR "
                + module.getNameField() + " LIKE '%" + value + "%')";
    }

    public static String ids(ModuleDefinition module, List<String> ids) {
        StringBuilder values = new StringBuilder();
        for (String id : ids) {
            if (id == null || !id.matches("\\d+")) {
                throw new IllegalArgumentException("记录FID格式不正确");
            }
            if (values.length() > 0) {
                values.append(",");
            }
            values.append(id);
        }
        return module.getIdField() + " IN (" + values + ")";
    }

    public static String businessCodes(ModuleDefinition module, List<String> rawCodes) {
        StringBuilder values = new StringBuilder();
        for (String rawCode : rawCodes) {
            String code = sanitizeExactCode(rawCode);
            if (values.length() > 0) {
                values.append(",");
            }
            values.append("'").append(code).append("'");
        }
        return module.getCodeField() + " IN (" + values + ")";
    }

    private static String sanitize(String rawQuery) {
        if (rawQuery == null) {
            throw new IllegalArgumentException("搜索内容不能为空");
        }

        String value = rawQuery.trim();
        if (value.length() < 2) {
            throw new IllegalArgumentException("请至少输入2个字符");
        }
        if (value.length() > 60) {
            throw new IllegalArgumentException("搜索内容不能超过60个字符");
        }

        return value
                .replace("%", "")
                .replace("_", "")
                .replace("[", "")
                .replace("]", "")
                .replace("'", "''");
    }

    private static String sanitizeExactCode(String rawCode) {
        if (rawCode == null) {
            throw new IllegalArgumentException("物料编码不能为空");
        }

        String value = rawCode.trim();
        if (value.isEmpty()) {
            throw new IllegalArgumentException("物料编码不能为空");
        }
        if (value.length() > 120) {
            throw new IllegalArgumentException("物料编码不能超过120个字符");
        }

        return value.replace("'", "''");
    }
}
