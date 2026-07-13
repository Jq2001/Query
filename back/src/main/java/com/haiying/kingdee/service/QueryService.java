package com.haiying.kingdee.service;

import com.haiying.kingdee.dto.RecordResponse;
import com.haiying.kingdee.dto.SuggestionResponse;
import com.haiying.kingdee.module.ModuleDefinition;

import java.util.List;

public interface QueryService {

    boolean checkAuthentication();

    List<SuggestionResponse> suggestions(
            ModuleDefinition module,
            String query,
            int requestedLimit
    );

    List<RecordResponse> records(ModuleDefinition module, List<String> codes);
}
