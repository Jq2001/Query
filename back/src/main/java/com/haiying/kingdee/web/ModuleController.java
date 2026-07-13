package com.haiying.kingdee.web;

import com.haiying.kingdee.dto.ModuleResponse;
import com.haiying.kingdee.dto.RecordRequest;
import com.haiying.kingdee.dto.RecordResponse;
import com.haiying.kingdee.dto.SuggestionResponse;
import com.haiying.kingdee.module.ModuleDefinition;
import com.haiying.kingdee.module.ModuleRegistry;
import com.haiying.kingdee.service.QueryService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.Size;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Validated
@RestController
@RequestMapping("/api")
public class ModuleController {

    private final ModuleRegistry moduleRegistry;
    private final QueryService queryService;

    public ModuleController(
            ModuleRegistry moduleRegistry,
            QueryService queryService
    ) {
        this.moduleRegistry = moduleRegistry;
        this.queryService = queryService;
    }

    @GetMapping("/modules")
    public List<ModuleResponse> modules() {
        List<ModuleResponse> result = new ArrayList<ModuleResponse>();
        for (ModuleDefinition module : moduleRegistry.findAll()) {
            result.add(new ModuleResponse(module));
        }
        return result;
    }

    @GetMapping("/modules/{moduleKey}/suggestions")
    public List<SuggestionResponse> suggestions(
            @PathVariable String moduleKey,
            @RequestParam("q") @Size(min = 2, max = 60) String query,
            @RequestParam(value = "limit", defaultValue = "8")
            @Min(1) @Max(10) int limit
    ) {
        return queryService.suggestions(moduleRegistry.require(moduleKey), query, limit);
    }

    @PostMapping("/modules/{moduleKey}/records")
    public List<RecordResponse> records(
            @PathVariable String moduleKey,
            @Valid @RequestBody RecordRequest request
    ) {
        return queryService.records(moduleRegistry.require(moduleKey), request.getCodes());
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("status", queryService.checkAuthentication() ? "UP" : "DOWN");
        result.put("service", "Kingdee WebAPI");
        return Collections.unmodifiableMap(result);
    }
}
