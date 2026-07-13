package com.haiying.kingdee.dto;

import java.util.ArrayList;
import java.util.List;

public class FieldCapabilitySnapshot {

    private String moduleKey;
    private String formId;
    private String configFingerprint;
    private String validatedAt;
    private List<String> validFields = new ArrayList<String>();
    private List<String> invalidFields = new ArrayList<String>();

    public FieldCapabilitySnapshot() {
    }

    public FieldCapabilitySnapshot(
            String moduleKey,
            String formId,
            String configFingerprint,
            String validatedAt,
            List<String> validFields,
            List<String> invalidFields
    ) {
        this.moduleKey = moduleKey;
        this.formId = formId;
        this.configFingerprint = configFingerprint;
        this.validatedAt = validatedAt;
        this.validFields = new ArrayList<String>(validFields);
        this.invalidFields = new ArrayList<String>(invalidFields);
    }

    public String getModuleKey() {
        return moduleKey;
    }

    public void setModuleKey(String moduleKey) {
        this.moduleKey = moduleKey;
    }

    public String getFormId() {
        return formId;
    }

    public void setFormId(String formId) {
        this.formId = formId;
    }

    public String getConfigFingerprint() {
        return configFingerprint;
    }

    public void setConfigFingerprint(String configFingerprint) {
        this.configFingerprint = configFingerprint;
    }

    public String getValidatedAt() {
        return validatedAt;
    }

    public void setValidatedAt(String validatedAt) {
        this.validatedAt = validatedAt;
    }

    public List<String> getValidFields() {
        return validFields;
    }

    public void setValidFields(List<String> validFields) {
        this.validFields = validFields == null
                ? new ArrayList<String>()
                : new ArrayList<String>(validFields);
    }

    public List<String> getInvalidFields() {
        return invalidFields;
    }

    public void setInvalidFields(List<String> invalidFields) {
        this.invalidFields = invalidFields == null
                ? new ArrayList<String>()
                : new ArrayList<String>(invalidFields);
    }
}
