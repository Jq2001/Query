package com.haiying.kingdee.dto;

public class FieldValidationResponse {

    private final FieldCapabilitySnapshot capability;
    private final int probeCount;

    public FieldValidationResponse(
            FieldCapabilitySnapshot capability,
            int probeCount
    ) {
        this.capability = capability;
        this.probeCount = probeCount;
    }

    public FieldCapabilitySnapshot getCapability() {
        return capability;
    }

    public int getProbeCount() {
        return probeCount;
    }
}
