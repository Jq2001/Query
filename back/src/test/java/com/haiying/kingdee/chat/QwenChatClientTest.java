package com.haiying.kingdee.chat;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class QwenChatClientTest {

    @Test
    void disablesThinkingForDashScope() {
        QwenRuntimeConfig runtimeConfig = new QwenRuntimeConfig(
                "https://dashscope.aliyuncs.com/compatible-mode/v1/",
                "test-key",
                "qwen-plus"
        );
        QwenChatClient client = client(runtimeConfig);

        Map<String, Object> request = client.completionRequest(
                runtimeConfig.get(), "system", "user"
        );

        assertThat(request).containsEntry("enable_thinking", false);
        assertThat(request).doesNotContainKey("chat_template_kwargs");
        assertThat(request).containsEntry("max_tokens", 512);
    }

    @Test
    @SuppressWarnings("unchecked")
    void disablesThinkingForVllmCompatibleEndpoint() {
        QwenRuntimeConfig runtimeConfig = new QwenRuntimeConfig(
                "http://127.0.0.1:8000/v1/",
                "test-key",
                "qwen-main"
        );
        QwenChatClient client = client(runtimeConfig);

        Map<String, Object> request = client.completionRequest(
                runtimeConfig.get(), "system", "user"
        );

        assertThat(request).doesNotContainKey("enable_thinking");
        Map<String, Object> templateArguments =
                (Map<String, Object>) request.get("chat_template_kwargs");
        assertThat(templateArguments).containsEntry("enable_thinking", false);
    }

    private QwenChatClient client(QwenRuntimeConfig runtimeConfig) {
        return new QwenChatClient(
                runtimeConfig, 1, 1, 512, new ObjectMapper()
        );
    }
}
