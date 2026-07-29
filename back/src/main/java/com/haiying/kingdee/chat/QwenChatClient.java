package com.haiying.kingdee.chat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.haiying.kingdee.exception.AiServiceException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Component
public class QwenChatClient {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(QwenChatClient.class);

    private final QwenRuntimeConfig runtimeConfig;
    private final int maxTokens;
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    public QwenChatClient(
            QwenRuntimeConfig runtimeConfig,
            @Value("${qwen.connect-timeout-seconds:5}") int connectTimeoutSeconds,
            @Value("${qwen.read-timeout-seconds:60}") int readTimeoutSeconds,
            @Value("${qwen.max-tokens:512}") int maxTokens,
            ObjectMapper objectMapper
    ) {
        this.runtimeConfig = runtimeConfig;
        this.maxTokens = maxTokens;
        this.objectMapper = objectMapper;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(connectTimeoutSeconds * 1000);
        factory.setReadTimeout(readTimeoutSeconds * 1000);
        this.restTemplate = new RestTemplate(factory);
    }

    public String complete(String systemPrompt, String userPrompt) {
        QwenRuntimeConfig.Config config = runtimeConfig.get();
        ensureConfigured(config);
        Map<String, Object> request = completionRequest(
                config, systemPrompt, userPrompt
        );

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("Authorization", "Bearer " + config.getApiKey());
        long startedAt = System.nanoTime();
        boolean success = false;
        try {
            ResponseEntity<String> response = restTemplate.postForEntity(
                    endpoint(config.getBaseUrl()),
                    new HttpEntity<Map<String, Object>>(request, headers),
                    String.class
            );
            String content = readContent(response.getBody());
            success = true;
            return content;
        } catch (HttpStatusCodeException exception) {
            throw new AiServiceException(
                    "千问服务返回错误（HTTP " + exception.getRawStatusCode() + "）",
                    exception
            );
        } catch (RestClientException exception) {
            throw new AiServiceException("无法连接千问服务，请检查内网模型配置", exception);
        } finally {
            LOGGER.info(
                    "qwen_completion_elapsed_ms={} success={} model={}",
                    elapsedMillis(startedAt),
                    success,
                    config.getModel()
            );
        }
    }

    Map<String, Object> completionRequest(
            QwenRuntimeConfig.Config config,
            String systemPrompt,
            String userPrompt
    ) {
        Map<String, Object> request = new LinkedHashMap<String, Object>();
        request.put("model", config.getModel());
        request.put("messages", messages(systemPrompt, userPrompt));
        request.put("temperature", 0);
        request.put("max_tokens", maxTokens);
        request.put("stream", false);
        disableThinking(request, config.getBaseUrl());
        return request;
    }

    private void disableThinking(Map<String, Object> request, String baseUrl) {
        if (isDashScope(baseUrl)) {
            request.put("enable_thinking", false);
            return;
        }
        Map<String, Object> templateArguments =
                new LinkedHashMap<String, Object>();
        templateArguments.put("enable_thinking", false);
        request.put("chat_template_kwargs", templateArguments);
    }

    private boolean isDashScope(String baseUrl) {
        try {
            String host = URI.create(baseUrl).getHost();
            if (host == null) {
                return false;
            }
            String normalizedHost = host.toLowerCase(Locale.ROOT);
            return "aliyuncs.com".equals(normalizedHost)
                    || normalizedHost.endsWith(".aliyuncs.com");
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }

    public String testConnection() {
        QwenRuntimeConfig.Config config = runtimeConfig.get();
        ensureConfigured(config);
        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", "Bearer " + config.getApiKey());
        try {
            ResponseEntity<String> response = restTemplate.exchange(
                    config.getBaseUrl() + "models",
                    HttpMethod.GET,
                    new HttpEntity<Void>(headers),
                    String.class
            );
            if (!containsModel(response.getBody(), config.getModel())) {
                throw new AiServiceException(
                        "千问服务可连接，但模型列表中未找到：" + config.getModel()
                );
            }
            return config.getModel();
        } catch (AiServiceException exception) {
            throw exception;
        } catch (HttpStatusCodeException exception) {
            throw new AiServiceException(
                    "千问连接测试失败（HTTP " + exception.getRawStatusCode() + "）",
                    exception
            );
        } catch (RestClientException exception) {
            throw new AiServiceException("无法连接千问服务，请检查 API 地址", exception);
        }
    }

    private List<Map<String, String>> messages(String system, String user) {
        List<Map<String, String>> messages =
                new ArrayList<Map<String, String>>();
        messages.add(message("system", system));
        messages.add(message("user", user));
        return messages;
    }

    private Map<String, String> message(String role, String content) {
        Map<String, String> result = new LinkedHashMap<String, String>();
        result.put("role", role);
        result.put("content", content);
        return result;
    }

    private String readContent(String body) {
        try {
            JsonNode root = objectMapper.readTree(body);
            JsonNode content = root.path("choices").path(0).path("message").path("content");
            if (!content.isTextual() || content.asText().trim().isEmpty()) {
                throw new AiServiceException("千问未返回可用的查询计划");
            }
            return content.asText();
        } catch (AiServiceException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new AiServiceException("无法解析千问响应", exception);
        }
    }

    private boolean containsModel(String body, String expectedModel) {
        try {
            JsonNode data = objectMapper.readTree(body).path("data");
            if (!data.isArray()) {
                throw new AiServiceException("千问模型列表响应格式不正确");
            }
            for (JsonNode item : data) {
                if (expectedModel.equals(item.path("id").asText())) {
                    return true;
                }
            }
            return false;
        } catch (AiServiceException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new AiServiceException("无法解析千问模型列表", exception);
        }
    }

    private void ensureConfigured(QwenRuntimeConfig.Config config) {
        if (config.getBaseUrl().isEmpty() || !config.isApiKeyConfigured()) {
            throw new AiServiceException(
                    "千问服务尚未配置，请设置 QWEN_BASE_URL 和 QWEN_API_KEY"
            );
        }
    }

    private String endpoint(String rawBaseUrl) {
        return rawBaseUrl + "chat/completions";
    }

    private long elapsedMillis(long startedAt) {
        return (System.nanoTime() - startedAt) / 1_000_000L;
    }
}
