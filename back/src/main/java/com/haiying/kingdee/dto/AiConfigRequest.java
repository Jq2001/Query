package com.haiying.kingdee.dto;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

public class AiConfigRequest {

    @NotBlank(message = "请输入千问 API 地址")
    @Size(max = 500, message = "千问 API 地址不能超过500个字符")
    private String baseUrl;

    @Size(max = 1000, message = "千问 API Key 不能超过1000个字符")
    private String apiKey;

    @NotBlank(message = "请输入模型名称")
    @Size(max = 120, message = "模型名称不能超过120个字符")
    private String model;

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }
}
