package com.haiying.kingdee.web;

import com.haiying.kingdee.dto.FieldCapabilitySnapshot;
import com.haiying.kingdee.dto.FieldValidationResponse;
import com.haiying.kingdee.module.ModuleDefinition;
import com.haiying.kingdee.module.ModuleRegistry;
import com.haiying.kingdee.service.FieldCapabilityRegistry;
import com.haiying.kingdee.service.FieldValidationService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/modules")
@ConditionalOnProperty(name = "kingdee.mock.enabled", havingValue = "false", matchIfMissing = true)
public class FieldValidationController {

    private final ModuleRegistry moduleRegistry;
    private final FieldCapabilityRegistry capabilityRegistry;
    private final FieldValidationService validationService;

    public FieldValidationController(
            ModuleRegistry moduleRegistry,
            FieldCapabilityRegistry capabilityRegistry,
            FieldValidationService validationService
    ) {
        this.moduleRegistry = moduleRegistry;
        this.capabilityRegistry = capabilityRegistry;
        this.validationService = validationService;
    }

    @PostMapping("/{moduleKey}/field-validation")
    public FieldValidationResponse validate(@PathVariable String moduleKey) {
        return validationService.validate(moduleRegistry.require(moduleKey));
    }

    @GetMapping("/{moduleKey}/field-validation")
    public Map<String, Object> status(@PathVariable String moduleKey) {
        ModuleDefinition module = moduleRegistry.require(moduleKey);
        FieldCapabilitySnapshot snapshot = capabilityRegistry.getSnapshot(module);
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("moduleKey", module.getKey());
        result.put("status", snapshot == null ? "UNVALIDATED" : "VALIDATED");
        result.put("capability", snapshot);
        return result;
    }
}
