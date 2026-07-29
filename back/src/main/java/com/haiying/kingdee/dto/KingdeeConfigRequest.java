package com.haiying.kingdee.dto;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

public class KingdeeConfigRequest {

    @NotBlank(message = "请输入金蝶服务器地址")
    @Size(max = 500, message = "金蝶服务器地址不能超过500个字符")
    private String serverUrl;

    @NotBlank(message = "请输入数据中心代码或ID")
    @Size(max = 200, message = "数据中心代码或ID不能超过200个字符")
    private String accountId;

    @NotBlank(message = "请输入应用ID")
    @Size(max = 200, message = "应用ID不能超过200个字符")
    private String appId;

    @Size(max = 1000, message = "应用密钥不能超过1000个字符")
    private String appSecret;

    @NotBlank(message = "请输入集成用户名")
    @Size(max = 200, message = "集成用户名不能超过200个字符")
    private String userName;

    @NotNull(message = "请输入语言ID")
    @Min(value = 1, message = "语言ID必须大于0")
    @Max(value = 999999, message = "语言ID格式不正确")
    private Integer languageId;

    @Size(max = 200, message = "组织编码不能超过200个字符")
    private String organizationNumber;

    public String getServerUrl() {
        return serverUrl;
    }

    public void setServerUrl(String serverUrl) {
        this.serverUrl = serverUrl;
    }

    public String getAccountId() {
        return accountId;
    }

    public void setAccountId(String accountId) {
        this.accountId = accountId;
    }

    public String getAppId() {
        return appId;
    }

    public void setAppId(String appId) {
        this.appId = appId;
    }

    public String getAppSecret() {
        return appSecret;
    }

    public void setAppSecret(String appSecret) {
        this.appSecret = appSecret;
    }

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    public Integer getLanguageId() {
        return languageId;
    }

    public void setLanguageId(Integer languageId) {
        this.languageId = languageId;
    }

    public String getOrganizationNumber() {
        return organizationNumber;
    }

    public void setOrganizationNumber(String organizationNumber) {
        this.organizationNumber = organizationNumber;
    }
}
