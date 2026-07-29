package com.haiying.kingdee.gateway;

import com.google.gson.Gson;
import com.haiying.kingdee.config.KingdeeClientFactory;
import com.haiying.kingdee.exception.AppException;
import com.haiying.kingdee.exception.KingdeeAuthException;
import com.haiying.kingdee.exception.KingdeeBusyException;
import com.haiying.kingdee.exception.KingdeeFieldException;
import com.haiying.kingdee.exception.KingdeeNetworkException;
import com.haiying.kingdee.exception.KingdeeQueryException;
import com.haiying.kingdee.module.ModuleDefinition;
import com.kingdee.bos.webapi.sdk.K3CloudApi;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.time.Duration;
import java.util.function.Predicate;
import java.util.function.Supplier;

@Component
@ConditionalOnProperty(name = "kingdee.mock.enabled", havingValue = "false", matchIfMissing = true)
public class SdkKingdeeGateway implements KingdeeGateway {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(SdkKingdeeGateway.class);

    private final KingdeeClientFactory clientFactory;
    private final Gson gson;
    private final BillQueryResponseParser responseParser;
    private final Semaphore requestPermits;
    private final long acquireTimeoutMillis;
    private final CircuitBreaker circuitBreaker;

    public SdkKingdeeGateway(
            KingdeeClientFactory clientFactory,
            Gson gson,
            BillQueryResponseParser responseParser,
            @Value("${kingdee.client.max-concurrent-requests:8}") int maxConcurrentRequests,
            @Value("${kingdee.client.acquire-timeout-millis:500}") long acquireTimeoutMillis,
            @Value("${kingdee.circuit-breaker.failure-rate-threshold:50}")
            float failureRateThreshold,
            @Value("${kingdee.circuit-breaker.sliding-window-size:10}")
            int slidingWindowSize,
            @Value("${kingdee.circuit-breaker.minimum-number-of-calls:5}")
            int minimumNumberOfCalls,
            @Value("${kingdee.circuit-breaker.open-state-seconds:20}")
            long openStateSeconds
    ) {
        if (maxConcurrentRequests <= 0) {
            throw new IllegalArgumentException("金蝶最大并发数必须大于0");
        }
        if (acquireTimeoutMillis < 0) {
            throw new IllegalArgumentException("金蝶并发等待时间不能小于0");
        }
        this.clientFactory = clientFactory;
        this.gson = gson;
        this.responseParser = responseParser;
        this.requestPermits = new Semaphore(maxConcurrentRequests, true);
        this.acquireTimeoutMillis = acquireTimeoutMillis;
        this.circuitBreaker = CircuitBreaker.of(
                "kingdee-webapi",
                CircuitBreakerConfig.custom()
                        .failureRateThreshold(failureRateThreshold)
                        .slidingWindowSize(slidingWindowSize)
                        .minimumNumberOfCalls(minimumNumberOfCalls)
                        .waitDurationInOpenState(Duration.ofSeconds(openStateSeconds))
                        .recordException(new Predicate<Throwable>() {
                            @Override
                            public boolean test(Throwable throwable) {
                                return throwable instanceof KingdeeNetworkException
                                        || throwable instanceof KingdeeQueryException;
                            }
                        })
                        .build()
        );
    }

    @Override
    public boolean checkAuthentication() {
        long startedAt = System.currentTimeMillis();
        try {
            boolean success = executeProtected(new CheckedSupplier<Boolean>() {
                @Override
                public Boolean get() throws Exception {
                    return clientFactory.createClient()
                            .CheckAuthInfo()
                            .getResponseStatus()
                            .isIsSuccess();
                }
            }, "金蝶鉴权检查失败，请检查金蝶地址、账套、应用ID、密钥和集成用户名");
            LOGGER.info(
                    "kingdee_auth_check success={} durationMs={}",
                    success,
                    elapsed(startedAt)
            );
            return success;
        } catch (AppException exception) {
            throw exception;
        }
    }

    @Override
    public List<List<Object>> executeBillQuery(
            final ModuleDefinition module,
            final List<String> fieldKeys,
            final String filterString,
            final int limit
    ) {
        return executeBillQuery(module, fieldKeys, filterString, 0, limit);
    }

    @Override
    public List<List<Object>> executeBillQuery(
            final ModuleDefinition module,
            final List<String> fieldKeys,
            final String filterString,
            final int startRow,
            final int limit
    ) {
        final Map<String, Object> query = new LinkedHashMap<String, Object>();
        query.put("FormId", module.getFormId());
        query.put("FieldKeys", join(fieldKeys));
        query.put("FilterString", filterString == null ? "" : filterString);
        query.put("OrderString", module.getCodeField() + " ASC");
        query.put("StartRow", Math.max(0, startRow));
        query.put("Limit", Math.max(1, limit));

        long startedAt = System.currentTimeMillis();
        try {
            String responseJson = executeProtected(
                    new CheckedSupplier<String>() {
                @Override
                public String get() throws Exception {
                    K3CloudApi client = clientFactory.createClient();
                    return client.executeBillQueryJson(gson.toJson(query));
                }
            }, "调用金蝶查询接口失败，请联系管理员查看后端日志");
            List<List<Object>> rows = responseParser.parse(responseJson, fieldKeys);
            if (rows == null) {
                rows = new ArrayList<List<Object>>();
            }
            LOGGER.info(
                    "kingdee_execute_success formId={} fieldCount={} startRow={} limit={} rowCount={} durationMs={}",
                    module.getFormId(),
                    fieldKeys.size(),
                    startRow,
                    limit,
                    rows.size(),
                    elapsed(startedAt)
            );
            return rows;
        } catch (AppException exception) {
            LOGGER.warn(
                    "kingdee_execute_failed formId={} fieldCount={} startRow={} limit={} durationMs={} code={} reason={}",
                    module.getFormId(),
                    fieldKeys.size(),
                    startRow,
                    limit,
                    elapsed(startedAt),
                    exception.getCode(),
                    readableMessage(exception)
            );
            throw exception;
        } catch (Exception exception) {
            LOGGER.warn(
                    "kingdee_execute_failed formId={} fieldCount={} startRow={} limit={} durationMs={} reason={}",
                    module.getFormId(),
                    fieldKeys.size(),
                    startRow,
                    limit,
                    elapsed(startedAt),
                    readableMessage(exception)
            );
            throw classifyKingdeeException(
                    exception,
                    "调用金蝶查询接口失败，请联系管理员查看后端日志"
            );
        }
    }

    private <T> T executeProtected(
            final CheckedSupplier<T> supplier,
            final String fallbackMessage
    ) {
        Supplier<T> classifiedInvocation = new Supplier<T>() {
            @Override
            public T get() {
                try {
                    return withPermit(supplier);
                } catch (AppException exception) {
                    throw exception;
                } catch (Exception exception) {
                    throw classifyKingdeeException(exception, fallbackMessage);
                }
            }
        };

        try {
            return circuitBreaker.executeSupplier(classifiedInvocation);
        } catch (CallNotPermittedException exception) {
            LOGGER.warn("kingdee_circuit_open state={}", circuitBreaker.getState());
            throw new KingdeeBusyException("金蝶服务连续失败，系统正在短暂保护，请稍后重试", exception);
        }
    }

    private <T> T withPermit(CheckedSupplier<T> supplier) throws Exception {
        boolean acquired = false;
        try {
            acquired = requestPermits.tryAcquire(
                    acquireTimeoutMillis,
                    TimeUnit.MILLISECONDS
            );
            if (!acquired) {
                throw new KingdeeBusyException("当前查询人数较多，请稍后重试");
            }
            return supplier.get();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new KingdeeBusyException("查询等待被中断，请重新操作", exception);
        } finally {
            if (acquired) {
                requestPermits.release();
            }
        }
    }

    private AppException classifyKingdeeException(
            Exception exception,
            String fallbackMessage
    ) {
        String message = readableMessage(exception);
        String lower = message.toLowerCase(Locale.ROOT);

        if (containsAny(lower, "login", "auth", "unauthorized", "appid", "appsecret")
                || message.contains("登录")
                || message.contains("鉴权")
                || message.contains("认证")
                || message.contains("权限")) {
            return new KingdeeAuthException(
                    "金蝶鉴权失败，请检查金蝶地址、数据中心、应用ID、应用密钥和集成用户名",
                    exception
            );
        }

        if (containsAny(
                lower,
                "connect",
                "connection",
                "timed out",
                "timeout",
                "refused",
                "unreachable",
                "unknown host",
                "no route"
        ) || message.contains("连接") || message.contains("超时") || message.contains("网络")) {
            return new KingdeeNetworkException(
                    "无法连接金蝶服务，请检查内网地址、端口、防火墙和金蝶站点是否正常",
                    exception
            );
        }

        if (containsAny(lower, "field", "fieldkeys", "column", "invalid field")
                || message.contains("字段")
                || message.contains("列名")
                || message.contains("不存在")) {
            return new KingdeeFieldException(
                    "金蝶字段查询失败，可能是字段标识不存在、字段未发布，或当前集成用户没有权限",
                    exception
            );
        }

        return new KingdeeQueryException(fallbackMessage + "：" + message, exception);
    }

    private boolean containsAny(String source, String... needles) {
        for (String needle : needles) {
            if (source.contains(needle)) {
                return true;
            }
        }
        return false;
    }

    private String join(List<String> fields) {
        StringBuilder result = new StringBuilder();
        for (String field : fields) {
            if (result.length() > 0) {
                result.append(",");
            }
            result.append(field);
        }
        return result.toString();
    }

    private long elapsed(long startedAt) {
        return System.currentTimeMillis() - startedAt;
    }

    private String readableMessage(Throwable exception) {
        String message = exception.getMessage();
        return message == null || message.trim().isEmpty()
                ? exception.getClass().getSimpleName()
                : message;
    }

    private interface CheckedSupplier<T> {
        T get() throws Exception;
    }
}
