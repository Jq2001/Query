package com.haiying.kingdee.chat;

import org.springframework.beans.factory.annotation.Autowired;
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
public class QwenRuntimeConfig {

    private final Config startupConfig;
    private final String startupSource;
    private final AtomicReference<Config> current;
    private volatile boolean runtimeOverride;

    @Autowired
    public QwenRuntimeConfig(
            @Value("${qwen.config-file:config/qwen.properties}") String configFile,
            @Value("${qwen.base-url:}") String baseUrl,
            @Value("${qwen.api-key:}") String apiKey,
            @Value("${qwen.model:qwen-main}") String model
    ) {
        Path path = Paths.get(configFile).toAbsolutePath().normalize();
        if (Files.isRegularFile(path)) {
            this.startupConfig = read(path);
            this.startupSource = "FILE";
        } else {
            this.startupConfig = startupConfig(baseUrl, apiKey, model);
            this.startupSource = "ENVIRONMENT";
        }
        this.current = new AtomicReference<Config>(startupConfig);
    }

    public QwenRuntimeConfig(String baseUrl, String apiKey, String model) {
        this("", baseUrl, apiKey, model);
    }

    public Config get() {
        return current.get();
    }

    public boolean isRuntimeOverride() {
        return runtimeOverride;
    }

    public String getStartupSource() {
        return startupSource;
    }

    public synchronized Config update(
            String rawBaseUrl,
            String rawApiKey,
            String rawModel
    ) {
        String baseUrl = validateBaseUrl(rawBaseUrl);
        String model = validateModel(rawModel);
        String suppliedKey = trim(rawApiKey);
        String apiKey = suppliedKey.isEmpty() ? current.get().getApiKey() : suppliedKey;
        validateApiKey(apiKey);
        Config updated = new Config(baseUrl, apiKey, model);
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
            throw new IllegalArgumentException("无法读取千问配置文件：" + path, exception);
        }
        return startupConfig(
                properties.getProperty("QWEN_BASE_URL"),
                properties.getProperty("QWEN_API_KEY"),
                properties.getProperty("QWEN_MODEL")
        );
    }

    private Config startupConfig(String baseUrl, String apiKey, String model) {
        String normalizedBaseUrl = trim(baseUrl);
        if (!normalizedBaseUrl.isEmpty()) {
            normalizedBaseUrl = validateBaseUrl(normalizedBaseUrl);
        }
        return new Config(
                normalizedBaseUrl,
                trim(apiKey),
                defaultModel(model)
        );
    }

    private String validateBaseUrl(String raw) {
        String value = trim(raw);
        if (value.isEmpty()) {
            throw new IllegalArgumentException("请输入千问 API 地址");
        }
        if (value.length() > 500) {
            throw new IllegalArgumentException("千问 API 地址不能超过500个字符");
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
                        "千问 API 地址必须是有效的 HTTP 或 HTTPS 地址"
                );
            }
        } catch (URISyntaxException exception) {
            throw new IllegalArgumentException("千问 API 地址格式不正确");
        }
        return value.endsWith("/") ? value : value + "/";
    }

    private String validateModel(String raw) {
        String value = trim(raw);
        if (value.isEmpty()) {
            throw new IllegalArgumentException("请输入模型名称");
        }
        if (value.length() > 120 || value.contains("\r") || value.contains("\n")) {
            throw new IllegalArgumentException("模型名称格式不正确");
        }
        return value;
    }

    private void validateApiKey(String value) {
        if (value.isEmpty()) {
            throw new IllegalArgumentException("请输入千问 API Key");
        }
        if (value.length() > 1000 || value.contains("\r") || value.contains("\n")) {
            throw new IllegalArgumentException("千问 API Key 格式不正确");
        }
    }

    private String defaultModel(String raw) {
        String value = trim(raw);
        return value.isEmpty() ? "qwen-main" : value;
    }

    private String trim(String value) {
        return value == null ? "" : value.trim();
    }

    public static final class Config {

        private final String baseUrl;
        private final String apiKey;
        private final String model;

        private Config(String baseUrl, String apiKey, String model) {
            this.baseUrl = baseUrl;
            this.apiKey = apiKey;
            this.model = model;
        }

        public String getBaseUrl() {
            return baseUrl;
        }

        public String getApiKey() {
            return apiKey;
        }

        public String getModel() {
            return model;
        }

        public boolean isApiKeyConfigured() {
            return !apiKey.isEmpty();
        }
    }
}
