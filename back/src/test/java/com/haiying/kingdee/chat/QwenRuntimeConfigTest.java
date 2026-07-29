package com.haiying.kingdee.chat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class QwenRuntimeConfigTest {

    @TempDir
    Path temporaryDirectory;

    @Test
    void updatesInMemoryWithoutReturningOrReplacingExistingKeyWhenBlank() {
        QwenRuntimeConfig config = new QwenRuntimeConfig(
                "http://127.0.0.1:8000/v1/", "original-secret", "qwen-old"
        );

        QwenRuntimeConfig.Config updated = config.update(
                "http://127.0.0.1:9000/api/v1", "", "qwen-main"
        );

        assertThat(updated.getBaseUrl()).isEqualTo("http://127.0.0.1:9000/api/v1/");
        assertThat(updated.getApiKey()).isEqualTo("original-secret");
        assertThat(updated.getModel()).isEqualTo("qwen-main");
        assertThat(config.isRuntimeOverride()).isTrue();
    }

    @Test
    void resetRestoresEnvironmentValues() {
        QwenRuntimeConfig config = new QwenRuntimeConfig(
                "http://127.0.0.1:8000/v1/", "environment-secret", "qwen-env"
        );
        config.update("http://127.0.0.1:9000/v1/", "runtime-secret", "qwen-runtime");

        QwenRuntimeConfig.Config reset = config.reset();

        assertThat(reset.getApiKey()).isEqualTo("environment-secret");
        assertThat(reset.getModel()).isEqualTo("qwen-env");
        assertThat(config.isRuntimeOverride()).isFalse();
    }

    @Test
    void rejectsUnsafeOrIncompleteConfiguration() {
        QwenRuntimeConfig config = new QwenRuntimeConfig("", "", "qwen-main");

        assertThatThrownBy(() -> config.update(
                "file:///tmp/model", "secret", "qwen-main"
        )).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("HTTP");
        assertThatThrownBy(() -> config.update(
                "http://127.0.0.1:8000/v1/", "", "qwen-main"
        )).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("API Key");
    }

    @Test
    void configurationFileOverridesEnvironmentAndResetRestoresFileValues()
            throws Exception {
        Path file = temporaryDirectory.resolve("qwen.properties");
        String content = "QWEN_BASE_URL=http://127.0.0.1:8000/v1/\n"
                + "QWEN_API_KEY=file-secret\n"
                + "QWEN_MODEL=qwen-file\n";
        Files.write(file, content.getBytes(StandardCharsets.UTF_8));
        QwenRuntimeConfig config = new QwenRuntimeConfig(
                file.toString(),
                "http://127.0.0.1:9000/v1/",
                "environment-secret",
                "qwen-environment"
        );

        assertThat(config.get().getModel()).isEqualTo("qwen-file");
        assertThat(config.get().getApiKey()).isEqualTo("file-secret");
        assertThat(config.getStartupSource()).isEqualTo("FILE");

        config.update(
                "http://127.0.0.1:7000/v1/",
                "runtime-secret",
                "qwen-runtime"
        );
        assertThat(config.reset().getModel()).isEqualTo("qwen-file");
    }
}
