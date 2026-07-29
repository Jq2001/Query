package com.haiying.kingdee.config;

import com.haiying.kingdee.exception.KingdeeConfigException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.Reader;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;
import java.util.concurrent.atomic.AtomicReference;

@Component
public class KingdeeRuntimeConfig {

    private final Config startupConfig;
    private final AtomicReference<Config> current;
    private volatile boolean runtimeOverride;

    public KingdeeRuntimeConfig(
            @Value("${kingdee.config-file:config/kdwebapi.properties}") String configFile,
            @Value("${kingdee.mock.enabled:false}") boolean mockEnabled
    ) {
        Path path = Paths.get(configFile).toAbsolutePath().normalize();
        if (Files.isRegularFile(path)) {
            this.startupConfig = read(path);
        } else if (mockEnabled) {
            this.startupConfig = Config.empty();
        } else {
            throw new KingdeeConfigException("未找到金蝶SDK配置文件：" + path);
        }
        this.current = new AtomicReference<Config>(startupConfig);
    }

    public Config get() {
        return current.get();
    }

    public boolean isRuntimeOverride() {
        return runtimeOverride;
    }

    public synchronized Config update(
            String rawServerUrl,
            String rawAccountId,
            String rawAppId,
            String rawAppSecret,
            String rawUserName,
            Integer rawLanguageId,
            String rawOrganizationNumber
    ) {
        Config existing = current.get();
        String suppliedSecret = trim(rawAppSecret);
        String appSecret = suppliedSecret.isEmpty()
                ? existing.getAppSecret() : suppliedSecret;
        Config updated = new Config(
                validateServerUrl(rawServerUrl),
                required(rawAccountId, "请输入数据中心代码或ID", 200),
                required(rawAppId, "请输入应用ID", 200),
                secret(appSecret),
                required(rawUserName, "请输入集成用户名", 200),
                languageId(rawLanguageId),
                optional(rawOrganizationNumber, "组织编码", 200)
        );
        current.set(updated);
        runtimeOverride = true;
        return updated;
    }

    public synchronized Config reset() {
        current.set(startupConfig);
        runtimeOverride = false;
        return startupConfig;
    }

    private Config read(Path path) {
        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            properties.load(reader);
        } catch (IOException exception) {
            throw new KingdeeConfigException("无法读取金蝶SDK配置文件：" + path, exception);
        }
        try {
            return new Config(
                    validateServerUrl(required(properties, "X-KDApi-ServerUrl")),
                    required(properties, "X-KDApi-AcctID"),
                    required(properties, "X-KDApi-AppID"),
                    secret(required(properties, "X-KDApi-AppSec")),
                    required(properties, "X-KDApi-UserName"),
                    languageId(Integer.valueOf(required(properties, "X-KDApi-LCID"))),
                    optional(properties, "X-KDApi-OrgNum")
            );
        } catch (NumberFormatException exception) {
            throw new KingdeeConfigException(
                    "金蝶SDK配置 X-KDApi-LCID 必须是数字", exception
            );
        }
    }

    private String validateServerUrl(String raw) {
        String value = trim(raw);
        if (value.isEmpty()) {
            throw new IllegalArgumentException("请输入金蝶服务器地址");
        }
        if (value.length() > 500) {
            throw new IllegalArgumentException("金蝶服务器地址不能超过500个字符");
        }
        try {
            URI uri = new URI(value);
            String scheme = uri.getScheme();
            if (!("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme))
                    || uri.getHost() == null
                    || uri.getRawUserInfo() != null
                    || uri.getRawQuery() != null
                    || uri.getRawFragment() != null) {
                throw new IllegalArgumentException(
                        "金蝶服务器地址必须是有效的 HTTP 或 HTTPS 地址"
                );
            }
        } catch (URISyntaxException exception) {
            throw new IllegalArgumentException("金蝶服务器地址格式不正确");
        }
        return value.endsWith("/") ? value : value + "/";
    }

    private String required(String value, String message, int maxLength) {
        String result = trim(value);
        if (result.isEmpty()) {
            throw new IllegalArgumentException(message);
        }
        if (result.length() > maxLength || hasLineBreak(result)) {
            throw new IllegalArgumentException(message.replace("请输入", "") + "格式不正确");
        }
        return result;
    }

    private String optional(String value, String label, int maxLength) {
        String result = trim(value);
        if (result.length() > maxLength || hasLineBreak(result)) {
            throw new IllegalArgumentException(label + "格式不正确");
        }
        return result;
    }

    private String secret(String value) {
        String result = trim(value);
        if (result.isEmpty()) {
            throw new IllegalArgumentException("请输入应用密钥");
        }
        if (result.length() > 1000 || hasLineBreak(result)) {
            throw new IllegalArgumentException("应用密钥格式不正确");
        }
        return result;
    }

    private int languageId(Integer value) {
        if (value == null || value <= 0 || value > 999999) {
            throw new IllegalArgumentException("语言ID必须是有效的正整数");
        }
        return value;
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

    private boolean hasLineBreak(String value) {
        return value.contains("\r") || value.contains("\n");
    }

    private String trim(String value) {
        return value == null ? "" : value.trim();
    }

    public static final class Config {

        private final String serverUrl;
        private final String accountId;
        private final String appId;
        private final String appSecret;
        private final String userName;
        private final int languageId;
        private final String organizationNumber;

        private Config(
                String serverUrl,
                String accountId,
                String appId,
                String appSecret,
                String userName,
                int languageId,
                String organizationNumber
        ) {
            this.serverUrl = serverUrl;
            this.accountId = accountId;
            this.appId = appId;
            this.appSecret = appSecret;
            this.userName = userName;
            this.languageId = languageId;
            this.organizationNumber = organizationNumber;
        }

        private static Config empty() {
            return new Config("", "", "", "", "", 2052, "");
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

        public String getAppSecret() {
            return appSecret;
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
            return !appSecret.isEmpty();
        }
    }
}
