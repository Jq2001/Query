package com.haiying.kingdee.web;

import com.haiying.kingdee.chat.QwenRuntimeConfig;
import com.haiying.kingdee.dto.AiConfigRequest;
import com.haiying.kingdee.dto.AiConfigResponse;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.server.ResponseStatusException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AiConfigControllerTest {

    @Test
    void localRequestCanUpdateButResponseNeverContainsKey() {
        QwenRuntimeConfig config = new QwenRuntimeConfig("", "", "qwen-main");
        AiConfigController controller = new AiConfigController(config, null);
        MockHttpServletRequest servletRequest = new MockHttpServletRequest();
        servletRequest.setRemoteAddr("127.0.0.1");
        AiConfigRequest request = new AiConfigRequest();
        request.setBaseUrl("http://127.0.0.1:8000/v1/");
        request.setApiKey("never-return-this-key");
        request.setModel("qwen-main");

        AiConfigResponse response = controller.update(servletRequest, request);

        assertThat(response.isApiKeyConfigured()).isTrue();
        assertThat(response.getSource()).isEqualTo("RUNTIME");
        assertThat(response).extracting("baseUrl", "model")
                .containsExactly("http://127.0.0.1:8000/v1/", "qwen-main");
    }

    @Test
    void remoteRequestCannotReadOrModifyConfiguration() {
        AiConfigController controller = new AiConfigController(
                new QwenRuntimeConfig("", "", "qwen-main"),
                null
        );
        MockHttpServletRequest remote = new MockHttpServletRequest();
        remote.setRemoteAddr("192.168.1.25");

        assertThatThrownBy(() -> controller.get(remote))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("403");
    }
}
