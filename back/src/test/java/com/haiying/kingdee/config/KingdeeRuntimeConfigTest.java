package com.haiying.kingdee.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class KingdeeRuntimeConfigTest {

    @TempDir
    Path temporaryDirectory;

    @Test
    void runtimeUpdatePreservesSecretAndResetRestoresFileConfiguration() throws Exception {
        Path file = writeConfig();
        KingdeeRuntimeConfig runtimeConfig = new KingdeeRuntimeConfig(
                file.toString(), false
        );

        KingdeeRuntimeConfig.Config updated = runtimeConfig.update(
                "http://127.0.0.1:9000/K3Cloud",
                "runtime-account",
                "runtime-app",
                "",
                "runtime-user",
                2052,
                "runtime-org"
        );

        assertThat(updated.getServerUrl())
                .isEqualTo("http://127.0.0.1:9000/K3Cloud/");
        assertThat(updated.getAppSecret()).isEqualTo("startup-secret");
        assertThat(runtimeConfig.isRuntimeOverride()).isTrue();

        KingdeeRuntimeConfig.Config reset = runtimeConfig.reset();
        assertThat(reset.getAccountId()).isEqualTo("startup-account");
        assertThat(reset.getAppId()).isEqualTo("startup-app");
        assertThat(runtimeConfig.isRuntimeOverride()).isFalse();
    }

    @Test
    void mockModeCanStartWithoutConfigurationFile() {
        KingdeeRuntimeConfig runtimeConfig = new KingdeeRuntimeConfig(
                temporaryDirectory.resolve("missing.properties").toString(),
                true
        );

        assertThat(runtimeConfig.get().getServerUrl()).isEmpty();
        assertThat(runtimeConfig.get().isAppSecretConfigured()).isFalse();
        assertThat(runtimeConfig.get().getLanguageId()).isEqualTo(2052);
    }

    private Path writeConfig() throws Exception {
        Path file = temporaryDirectory.resolve("kdwebapi.properties");
        String content = "X-KDApi-ServerUrl=http://127.0.0.1:8088/K3Cloud/\n"
                + "X-KDApi-AcctID=startup-account\n"
                + "X-KDApi-AppID=startup-app\n"
                + "X-KDApi-AppSec=startup-secret\n"
                + "X-KDApi-UserName=startup-user\n"
                + "X-KDApi-LCID=2052\n"
                + "X-KDApi-OrgNum=startup-org\n";
        Files.write(file, content.getBytes(StandardCharsets.UTF_8));
        return file;
    }
}
