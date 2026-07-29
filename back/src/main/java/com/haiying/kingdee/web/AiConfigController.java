package com.haiying.kingdee.web;

import com.haiying.kingdee.chat.QwenRuntimeConfig;
import com.haiying.kingdee.chat.QwenChatClient;
import com.haiying.kingdee.dto.AiConnectionTestResponse;
import com.haiying.kingdee.dto.AiConfigRequest;
import com.haiying.kingdee.dto.AiConfigResponse;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;
import java.net.InetAddress;

@RestController
@RequestMapping("/api/ai/config")
public class AiConfigController {

    private final QwenRuntimeConfig runtimeConfig;
    private final QwenChatClient qwenChatClient;

    public AiConfigController(
            QwenRuntimeConfig runtimeConfig,
            QwenChatClient qwenChatClient
    ) {
        this.runtimeConfig = runtimeConfig;
        this.qwenChatClient = qwenChatClient;
    }

    @GetMapping
    public AiConfigResponse get(HttpServletRequest request) {
        requireLoopback(request);
        return response(runtimeConfig.get());
    }

    @PutMapping
    public AiConfigResponse update(
            HttpServletRequest servletRequest,
            @Valid @RequestBody AiConfigRequest request
    ) {
        requireLoopback(servletRequest);
        return response(runtimeConfig.update(
                request.getBaseUrl(), request.getApiKey(), request.getModel()
        ));
    }

    @PostMapping("/reset")
    public AiConfigResponse reset(HttpServletRequest request) {
        requireLoopback(request);
        return response(runtimeConfig.reset());
    }

    @PostMapping("/test")
    public AiConnectionTestResponse test(HttpServletRequest request) {
        requireLoopback(request);
        String model = qwenChatClient.testConnection();
        return new AiConnectionTestResponse(
                true,
                model,
                "连接成功，模型可用：" + model
        );
    }

    private AiConfigResponse response(QwenRuntimeConfig.Config config) {
        return new AiConfigResponse(
                config.getBaseUrl(),
                config.getModel(),
                config.isApiKeyConfigured(),
                runtimeConfig.isRuntimeOverride()
                        ? "RUNTIME" : runtimeConfig.getStartupSource()
        );
    }

    private void requireLoopback(HttpServletRequest request) {
        String remoteAddress = request.getRemoteAddr();
        try {
            if (remoteAddress != null
                    && InetAddress.getByName(remoteAddress).isLoopbackAddress()) {
                return;
            }
        } catch (Exception ignored) {
            // Fall through to the same forbidden response without trusting proxy headers.
        }
        throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "模型配置只允许在服务器本机修改"
        );
    }
}
