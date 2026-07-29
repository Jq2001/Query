package com.haiying.kingdee.chat;

import com.haiying.kingdee.module.ModuleDefinition;

public interface MaterialSearchService {

    MaterialSearchResult search(
            ModuleDefinition module,
            MaterialQueryPlan plan,
            int offset
    );
}
