package com.haiying.kingdee.web;

import com.haiying.kingdee.config.KingdeeConnectionTester;
import com.haiying.kingdee.config.KingdeeRuntimeConfig;
import com.haiying.kingdee.dto.KingdeeConfigRequest;
import com.haiying.kingdee.dto.KingdeeConfigResponse;
import com.haiying.kingdee.service.QueryCache;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.server.ResponseStatusException;

import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class KingdeeConfigControllerTest {

    @TempDir
    Path temporaryDirectory;

    @Test
    void localRequestCanUpdateButResponseNeverContainsSecret() {
        KingdeeConnectionTester tester = mock(KingdeeConnectionTester.class);
        when(tester.isAvailable()).thenReturn(true);
        KingdeeConfigController controller = controller(tester);
        MockHttpServletRequest local = new MockHttpServletRequest();
        local.setRemoteAddr("127.0.0.1");

        KingdeeConfigResponse response = controller.update(local, request());

        assertThat(response.isAppSecretConfigured()).isTrue();
        assertThat(response.getSource()).isEqualTo("RUNTIME");
        assertThat(response).extracting(
                "serverUrl", "accountId", "appId", "userName", "languageId"
        ).containsExactly(
                "http://127.0.0.1:8088/K3Cloud/",
                "test-account",
                "test-app",
                "test-user",
                2052
        );
        assertThat(response.getClass().getMethods())
                .noneMatch(method -> "getAppSecret".equals(method.getName()));
    }

    @Test
    void remoteRequestCannotReadOrModifyConfiguration() {
        KingdeeConfigController controller = controller(
                mock(KingdeeConnectionTester.class)
        );
        MockHttpServletRequest remote = new MockHttpServletRequest();
        remote.setRemoteAddr("192.168.1.25");

        assertThatThrownBy(() -> controller.get(remote))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("403");
    }

    @Test
    void localConnectionTestUsesCurrentGateway() {
        KingdeeConnectionTester tester = mock(KingdeeConnectionTester.class);
        KingdeeConfigController controller = controller(tester);
        MockHttpServletRequest local = new MockHttpServletRequest();
        local.setRemoteAddr("::1");

        assertThat(controller.test(local).isSuccess()).isTrue();
        verify(tester).test();
    }

    private KingdeeConfigController controller(KingdeeConnectionTester tester) {
        KingdeeRuntimeConfig config = new KingdeeRuntimeConfig(
                temporaryDirectory.resolve("missing.properties").toString(),
                true
        );
        return new KingdeeConfigController(
                config,
                tester,
                new QueryCache(20, 100, 0, 100)
        );
    }

    private KingdeeConfigRequest request() {
        KingdeeConfigRequest request = new KingdeeConfigRequest();
        request.setServerUrl("http://127.0.0.1:8088/K3Cloud");
        request.setAccountId("test-account");
        request.setAppId("test-app");
        request.setAppSecret("never-return-this-secret");
        request.setUserName("test-user");
        request.setLanguageId(2052);
        request.setOrganizationNumber("test-org");
        return request;
    }
}
