package com.haiying.kingdee.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
@ConfigurationProperties(prefix = "kingdee")
public class ModuleProperties {

    private List<Module> modules = new ArrayList<Module>();

    public List<Module> getModules() {
        return modules;
    }

    public void setModules(List<Module> modules) {
        this.modules = modules;
    }

    public static class Module {

        private String key;
        private String label;
        private String formId;
        private String idField;
        private String codeField;
        private String nameField;
        private String searchLabel;
        private String secondaryLabel;
        private String placeholder;
        private List<Field> fields = new ArrayList<Field>();

        public String getKey() {
            return key;
        }

        public void setKey(String key) {
            this.key = key;
        }

        public String getLabel() {
            return label;
        }

        public void setLabel(String label) {
            this.label = label;
        }

        public String getFormId() {
            return formId;
        }

        public void setFormId(String formId) {
            this.formId = formId;
        }

        public String getIdField() {
            return idField;
        }

        public void setIdField(String idField) {
            this.idField = idField;
        }

        public String getCodeField() {
            return codeField;
        }

        public void setCodeField(String codeField) {
            this.codeField = codeField;
        }

        public String getNameField() {
            return nameField;
        }

        public void setNameField(String nameField) {
            this.nameField = nameField;
        }

        public String getSearchLabel() {
            return searchLabel;
        }

        public void setSearchLabel(String searchLabel) {
            this.searchLabel = searchLabel;
        }

        public String getSecondaryLabel() {
            return secondaryLabel;
        }

        public void setSecondaryLabel(String secondaryLabel) {
            this.secondaryLabel = secondaryLabel;
        }

        public String getPlaceholder() {
            return placeholder;
        }

        public void setPlaceholder(String placeholder) {
            this.placeholder = placeholder;
        }

        public List<Field> getFields() {
            return fields;
        }

        public void setFields(List<Field> fields) {
            this.fields = fields;
        }
    }

    public static class Field {

        private String key;
        private String label;
        private String type = "text";
        private boolean table = true;

        public String getKey() {
            return key;
        }

        public void setKey(String key) {
            this.key = key;
        }

        public String getLabel() {
            return label;
        }

        public void setLabel(String label) {
            this.label = label;
        }

        public String getType() {
            return type;
        }

        public void setType(String type) {
            this.type = type;
        }

        public boolean isTable() {
            return table;
        }

        public void setTable(boolean table) {
            this.table = table;
        }
    }
}
