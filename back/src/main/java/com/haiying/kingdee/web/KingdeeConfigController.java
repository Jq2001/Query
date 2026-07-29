package com.haiying.kingdee.web;

import com.haiying.kingdee.config.KingdeeConnectionTester;
import com.haiying.kingdee.config.KingdeeRuntimeConfig;
import com.haiying.kingdee.dto.KingdeeConfigRequest;
import com.haiying.kingdee.dto.KingdeeConfigResponse;
import com.haiying.kingdee.dto.KingdeeConnectionTestResponse;
import com.haiying.kingdee.service.QueryCache;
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
@RequestMapping("/api/kingdee/config")
public class KingdeeConfigController {

    private final KingdeeRuntimeConfig runtimeConfig;
    private final KingdeeConnectionTester connectionTester;
    private final QueryCache queryCache;

    public KingdeeConfigController(
            KingdeeRuntimeConfig runtimeConfig,
            KingdeeConnectionTester connectionTester,
            QueryCache queryCache
    ) {
        this.runtimeConfig = runtimeConfig;
        this.connectionTester = connectionTester;
        this.queryCache = queryCache;
    }

    @GetMapping
    public KingdeeConfigResponse get(HttpServletRequest request) {
        requireLoopback(request);
        return response(runtimeConfig.get());
    }

    @PutMapping
    public KingdeeConfigResponse update(
            HttpServletRequest servletRequest,
            @Valid @RequestBody KingdeeConfigRequest request
    ) {
        requireLoopback(servletRequest);
        KingdeeRuntimeConfig.Config config = runtimeConfig.update(
                request.getServerUrl(),
                request.getAccountId(),
                request.getAppId(),
                request.getAppSecret(),
                request.getUserName(),
                request.getLanguageId(),
                request.getOrganizationNumber()
        );
        queryCache.clearAll();
        return response(config);
    }

    @PostMapping("/reset")
    public KingdeeConfigResponse reset(HttpServletRequest request) {
        requireLoopback(request);
        KingdeeRuntimeConfig.Config config = runtimeConfig.reset();
        queryCache.clearAll();
        return response(config);
    }

    @PostMapping("/test")
    public KingdeeConnectionTestResponse test(HttpServletRequest request) {
        requireLoopback(request);
        connectionTester.test();
        return new KingdeeConnectionTestResponse(true, "金蝶连接成功，鉴权已通过");
    }

    private KingdeeConfigResponse response(KingdeeRuntimeConfig.Config config) {
        return new KingdeeConfigResponse(
                config.getServerUrl(),
                config.getAccountId(),
                config.getAppId(),
                config.getUserName(),
                config.getLanguageId(),
                config.getOrganizationNumber(),
                config.isAppSecretConfigured(),
                connectionTester.isAvailable(),
                runtimeConfig.isRuntimeOverride() ? "RUNTIME" : "FILE"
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
            // Fall through without trusting proxy headers.
        }
        throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "金蝶配置只允许在服务器本机修改"
        );
    }
}
