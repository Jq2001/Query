package com.haiying.kingdee.dto;

import com.haiying.kingdee.module.FieldDefinition;
import com.haiying.kingdee.module.ModuleDefinition;

import java.util.List;

public class ModuleResponse {

    private final String key;
    private final String label;
    private final String searchLabel;
    private final String secondaryLabel;
    private final String placeholder;
    private final List<FieldDefinition> fields;

    public ModuleResponse(ModuleDefinition module) {
        this.key = module.getKey();
        this.label = module.getLabel();
        this.searchLabel = module.getSearchLabel();
        this.secondaryLabel = module.getSecondaryLabel();
        this.placeholder = module.getPlaceholder();
        this.fields = module.getFields();
    }

    public String getKey() {
        return key;
    }

    public String getLabel() {
        return label;
    }

    public String getSearchLabel() {
        return searchLabel;
    }

    public String getSecondaryLabel() {
        return secondaryLabel;
    }

    public String getPlaceholder() {
        return placeholder;
    }

    public List<FieldDefinition> getFields() {
        return fields;
    }
}
