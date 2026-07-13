package com.haiying.kingdee.module;

import com.haiying.kingdee.config.ModuleProperties;
import com.haiying.kingdee.exception.KingdeeConfigException;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class ModuleRegistry {

    private final Map<String, ModuleDefinition> modules =
            new LinkedHashMap<String, ModuleDefinition>();

    public ModuleRegistry(ModuleProperties properties) {
        if (properties.getModules() == null || properties.getModules().isEmpty()) {
            throw new KingdeeConfigException("未配置任何金蝶查询模块，请检查 kingdee.modules 配置");
        }

        for (ModuleProperties.Module module : properties.getModules()) {
            register(toDefinition(module));
        }
    }

    public Collection<ModuleDefinition> findAll() {
        return modules.values();
    }

    public ModuleDefinition require(String key) {
        ModuleDefinition module = modules.get(key);
        if (module == null) {
            throw new IllegalArgumentException("不支持的数据模块：" + key);
        }
        return module;
    }

    private void register(ModuleDefinition module) {
        if (modules.containsKey(module.getKey())) {
            throw new KingdeeConfigException("金蝶查询模块重复配置：" + module.getKey());
        }
        modules.put(module.getKey(), module);
    }

    private ModuleDefinition toDefinition(ModuleProperties.Module module) {
        requireText(module.getKey(), "模块 key");
        requireText(module.getLabel(), "模块名称");
        requireText(module.getFormId(), "模块表单 FormId");
        requireText(module.getIdField(), "模块内部ID字段");
        requireText(module.getCodeField(), "模块编码字段");
        requireText(module.getNameField(), "模块名称字段");

        List<FieldDefinition> fields = new ArrayList<FieldDefinition>();
        if (module.getFields() == null || module.getFields().isEmpty()) {
            throw new KingdeeConfigException("模块 " + module.getKey() + " 未配置查询字段");
        }
        for (ModuleProperties.Field field : module.getFields()) {
            requireText(field.getKey(), "字段标识");
            requireText(field.getLabel(), "字段名称");
            fields.add(new FieldDefinition(
                    field.getKey().trim(),
                    field.getLabel().trim(),
                    defaultText(field.getType(), "text"),
                    field.isTable()
            ));
        }

        return new ModuleDefinition(
                module.getKey().trim(),
                module.getLabel().trim(),
                module.getFormId().trim(),
                module.getIdField().trim(),
                module.getCodeField().trim(),
                module.getNameField().trim(),
                defaultText(module.getSearchLabel(), module.getCodeField() + " / " + module.getNameField()),
                defaultText(module.getSecondaryLabel(), module.getNameField()),
                defaultText(module.getPlaceholder(), "请输入关键字后从下拉框选择"),
                fields
        );
    }

    private void requireText(String value, String name) {
        if (value == null || value.trim().isEmpty()) {
            throw new KingdeeConfigException("金蝶查询模块配置缺少：" + name);
        }
    }

    private String defaultText(String value, String fallback) {
        return value == null || value.trim().isEmpty() ? fallback : value.trim();
    }
}
