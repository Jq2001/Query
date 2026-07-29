package com.haiying.kingdee.dto;

public class AiConfigResponse {

    private final String baseUrl;
    private final String model;
    private final boolean apiKeyConfigured;
    private final String source;

    public AiConfigResponse(
            String baseUrl,
            String model,
            boolean apiKeyConfigured,
            String source
    ) {
        this.baseUrl = baseUrl;
        this.model = model;
        this.apiKeyConfigured = apiKeyConfigured;
        this.source = source;
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public String getModel() {
        return model;
    }

    public boolean isApiKeyConfigured() {
        return apiKeyConfigured;
    }

    public String getSource() {
        return source;
    }
}
