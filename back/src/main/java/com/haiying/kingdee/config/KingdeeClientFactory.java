package com.haiying.kingdee.config;

import com.haiying.kingdee.exception.KingdeeConfigException;
import com.kingdee.bos.webapi.entity.IdentifyInfo;
import com.kingdee.bos.webapi.sdk.K3CloudApi;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

@Component
@ConditionalOnProperty(name = "kingdee.mock.enabled", havingValue = "false", matchIfMissing = true)
public class KingdeeClientFactory {

    private final IdentifyInfo identifyInfo;

    public KingdeeClientFactory(
            @Value("${kingdee.config-file}") String configFile,
            @Value("${kingdee.client.connect-timeout-seconds:5}") int connectTimeoutSeconds,
            @Value("${kingdee.client.request-timeout-seconds:15}") int requestTimeoutSeconds,
            @Value("${kingdee.client.stock-timeout-seconds:15}") int stockTimeoutSeconds
    ) {
        this.identifyInfo = loadIdentifyInfo(
                configFile,
                positive(connectTimeoutSeconds, "连接超时"),
                positive(requestTimeoutSeconds, "请求超时"),
                positive(stockTimeoutSeconds, "库存超时")
        );
    }

    public K3CloudApi createClient() {
        return new K3CloudApi(identifyInfo, false);
    }

    private IdentifyInfo loadIdentifyInfo(
            String configFile,
            int connectTimeoutSeconds,
            int requestTimeoutSeconds,
            int stockTimeoutSeconds
    ) {
        Path path = Paths.get(configFile).toAbsolutePath().normalize();
        if (!Files.isRegularFile(path)) {
            throw new KingdeeConfigException("未找到金蝶SDK配置文件：" + path);
        }

        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            properties.load(reader);
        } catch (IOException exception) {
            throw new KingdeeConfigException("无法读取金蝶SDK配置文件：" + path, exception);
        }

        try {
            IdentifyInfo info = new IdentifyInfo()
                    .setServerUrl(normalizeServerUrl(
                            required(properties, "X-KDApi-ServerUrl")
                    ))
                    .setdCID(required(properties, "X-KDApi-AcctID"))
                    .setAppId(required(properties, "X-KDApi-AppID"))
                    .setAppSecret(required(properties, "X-KDApi-AppSec"))
                    .setUserName(required(properties, "X-KDApi-UserName"))
                    .setlCID(Integer.parseInt(required(properties, "X-KDApi-LCID")));
            info.setConnectTimeout(connectTimeoutSeconds);
            info.setRequestTimeout(requestTimeoutSeconds);
            info.setStockTimeout(stockTimeoutSeconds);
            String orgNumber = optional(properties, "X-KDApi-OrgNum");
            if (!orgNumber.isEmpty()) {
                info.setOrgNum(orgNumber);
            }
            return info;
        } catch (NumberFormatException exception) {
            throw new KingdeeConfigException("金蝶SDK配置 X-KDApi-LCID 必须是数字", exception);
        }
    }

    private String required(Properties properties, String key) {
        String value = properties.getProperty(key);
        if (value == null || value.trim().isEmpty()) {
            throw new KingdeeConfigException("金蝶SDK配置缺少：" + key);
        }
        return value.trim();
    }

    private String optional(Properties properties, String key) {
        String value = properties.getProperty(key);
        return value == null ? "" : value.trim();
    }

    private int positive(int value, String name) {
        if (value <= 0) {
            throw new KingdeeConfigException(name + "必须大于0秒");
        }
        return value;
    }

    private String normalizeServerUrl(String serverUrl) {
        return serverUrl.endsWith("/") ? serverUrl : serverUrl + "/";
    }
}
