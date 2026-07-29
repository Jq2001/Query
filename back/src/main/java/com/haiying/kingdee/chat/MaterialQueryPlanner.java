package com.haiying.kingdee.chat;

import com.haiying.kingdee.module.ModuleDefinition;

public interface MaterialQueryPlanner {

    MaterialQueryPlan plan(
            String message,
            MaterialQueryPlan previousPlan,
            ModuleDefinition module
    );
}
