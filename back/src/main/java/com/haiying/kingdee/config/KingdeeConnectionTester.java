package com.haiying.kingdee.config;

import com.haiying.kingdee.exception.KingdeeAuthException;
import com.haiying.kingdee.gateway.KingdeeGateway;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

@Component
public class KingdeeConnectionTester {

    private final ObjectProvider<KingdeeGateway> gatewayProvider;

    public KingdeeConnectionTester(ObjectProvider<KingdeeGateway> gatewayProvider) {
        this.gatewayProvider = gatewayProvider;
    }

    public boolean isAvailable() {
        return gatewayProvider.getIfAvailable() != null;
    }

    public void test() {
        KingdeeGateway gateway = gatewayProvider.getIfAvailable();
        if (gateway == null) {
            throw new IllegalStateException(
                    "当前使用模拟物料数据，只有真实金蝶模式可以测试连接"
            );
        }
        if (!gateway.checkAuthentication()) {
            throw new KingdeeAuthException("金蝶连接成功，但鉴权未通过", null);
        }
    }
}
