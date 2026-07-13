package com.haiying.kingdee.gateway;

import com.haiying.kingdee.module.ModuleDefinition;

import java.util.List;

public interface KingdeeGateway {

    boolean checkAuthentication();

    List<List<Object>> executeBillQuery(
            ModuleDefinition module,
            List<String> fieldKeys,
            String filterString,
            int limit
    );
}
