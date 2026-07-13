package com.haiying.kingdee.module;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ModuleDefinition {

    private final String key;
    private final String label;
    private final String formId;
    private final String idField;
    private final String codeField;
    private final String nameField;
    private final String searchLabel;
    private final String secondaryLabel;
    private final String placeholder;
    private final List<FieldDefinition> fields;

    public ModuleDefinition(
            String key,
            String label,
            String formId,
            String idField,
            String codeField,
            String nameField,
            String searchLabel,
            String secondaryLabel,
            String placeholder,
            List<FieldDefinition> fields
    ) {
        this.key = key;
        this.label = label;
        this.formId = formId;
        this.idField = idField;
        this.codeField = codeField;
        this.nameField = nameField;
        this.searchLabel = searchLabel;
        this.secondaryLabel = secondaryLabel;
        this.placeholder = placeholder;
        this.fields = Collections.unmodifiableList(new ArrayList<FieldDefinition>(fields));
    }

    public String getKey() {
        return key;
    }

    public String getLabel() {
        return label;
    }

    public String getFormId() {
        return formId;
    }

    public String getIdField() {
        return idField;
    }

    public String getCodeField() {
        return codeField;
    }

    public String getNameField() {
        return nameField;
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
