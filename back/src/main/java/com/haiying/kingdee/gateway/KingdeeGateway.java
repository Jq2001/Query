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

    default List<List<Object>> executeBillQuery(
            ModuleDefinition module,
            List<String> fieldKeys,
            String filterString,
            int startRow,
            int limit
    ) {
        if (startRow != 0) {
            throw new UnsupportedOperationException("当前金蝶查询实现不支持分页");
        }
        return executeBillQuery(module, fieldKeys, filterString, limit);
    }
}
