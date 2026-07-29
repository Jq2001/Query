package com.haiying.kingdee.dto;

public class KingdeeConfigResponse {

    private final String serverUrl;
    private final String accountId;
    private final String appId;
    private final String userName;
    private final int languageId;
    private final String organizationNumber;
    private final boolean appSecretConfigured;
    private final boolean connectionTestAvailable;
    private final String source;

    public KingdeeConfigResponse(
            String serverUrl,
            String accountId,
            String appId,
            String userName,
            int languageId,
            String organizationNumber,
            boolean appSecretConfigured,
            boolean connectionTestAvailable,
            String source
    ) {
        this.serverUrl = serverUrl;
        this.accountId = accountId;
        this.appId = appId;
        this.userName = userName;
        this.languageId = languageId;
        this.organizationNumber = organizationNumber;
        this.appSecretConfigured = appSecretConfigured;
        this.connectionTestAvailable = connectionTestAvailable;
        this.source = source;
    }

    public String getServerUrl() {
        return serverUrl;
    }

    public String getAccountId() {
        return accountId;
    }

    public String getAppId() {
        return appId;
    }

    public String getUserName() {
        return userName;
    }

    public int getLanguageId() {
        return languageId;
    }

    public String getOrganizationNumber() {
        return organizationNumber;
    }

    public boolean isAppSecretConfigured() {
        return appSecretConfigured;
    }

    public boolean isConnectionTestAvailable() {
        return connectionTestAvailable;
    }

    public String getSource() {
        return source;
    }
}
