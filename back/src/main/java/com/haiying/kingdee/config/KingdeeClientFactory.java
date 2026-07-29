package com.haiying.kingdee.config;

import com.haiying.kingdee.exception.KingdeeConfigException;
import com.kingdee.bos.webapi.entity.IdentifyInfo;
import com.kingdee.bos.webapi.sdk.K3CloudApi;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "kingdee.mock.enabled", havingValue = "false", matchIfMissing = true)
public class KingdeeClientFactory {

    private final KingdeeRuntimeConfig runtimeConfig;
    private final int connectTimeoutSeconds;
    private final int requestTimeoutSeconds;
    private final int stockTimeoutSeconds;

    public KingdeeClientFactory(
            KingdeeRuntimeConfig runtimeConfig,
            @Value("${kingdee.client.connect-timeout-seconds:5}") int connectTimeoutSeconds,
            @Value("${kingdee.client.request-timeout-seconds:15}") int requestTimeoutSeconds,
            @Value("${kingdee.client.stock-timeout-seconds:15}") int stockTimeoutSeconds
    ) {
        this.runtimeConfig = runtimeConfig;
        this.connectTimeoutSeconds = positive(connectTimeoutSeconds, "连接超时");
        this.requestTimeoutSeconds = positive(requestTimeoutSeconds, "请求超时");
        this.stockTimeoutSeconds = positive(stockTimeoutSeconds, "库存超时");
    }

    public K3CloudApi createClient() {
        KingdeeRuntimeConfig.Config config = runtimeConfig.get();
        IdentifyInfo identifyInfo = new IdentifyInfo()
                .setServerUrl(config.getServerUrl())
                .setdCID(config.getAccountId())
                .setAppId(config.getAppId())
                .setAppSecret(config.getAppSecret())
                .setUserName(config.getUserName())
                .setlCID(config.getLanguageId());
        identifyInfo.setConnectTimeout(connectTimeoutSeconds);
        identifyInfo.setRequestTimeout(requestTimeoutSeconds);
        identifyInfo.setStockTimeout(stockTimeoutSeconds);
        if (!config.getOrganizationNumber().isEmpty()) {
            identifyInfo.setOrgNum(config.getOrganizationNumber());
        }
        return new K3CloudApi(identifyInfo, false);
    }

    private int positive(int value, String name) {
        if (value <= 0) {
            throw new KingdeeConfigException(name + "必须大于0秒");
        }
        return value;
    }
}
