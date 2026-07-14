package com.haiying.kingdee.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.haiying.kingdee.dto.FieldValidationResponse;
import com.haiying.kingdee.exception.KingdeeFieldException;
import com.haiying.kingdee.gateway.KingdeeGateway;
import com.haiying.kingdee.module.FieldDefinition;
import com.haiying.kingdee.module.ModuleDefinition;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FieldValidationServiceTest {

    @TempDir
    Path temporaryDirectory;

    @Test
    void locatesInvalidFieldsByBinarySplitAndPersistsCapability() {
        RejectingFieldGateway gateway = new RejectingFieldGateway(
                Arrays.asList("FBadOne", "FBadTwo")
        );
        FieldCapabilityRegistry registry = new FieldCapabilityRegistry(
                new ObjectMapper(),
                temporaryDirectory.resolve("field-capabilities.json").toString()
        );
        QueryCache cache = new QueryCache(20, 100, 120, 100);
        FieldValidationService service = new FieldValidationService(
                gateway,
                registry,
                cache
        );
        ModuleDefinition module = module();

        FieldValidationResponse response = service.validate(module);

        assertEquals(
                Arrays.asList("FBadOne", "FBadTwo"),
                response.getCapability().getInvalidFields()
        );
        assertTrue(response.getCapability().getValidFields().contains("FGoodOne"));
        assertTrue(response.getCapability().getValidFields().contains("FGoodTwo"));
        assertTrue(response.getProbeCount() < 15);
        assertTrue(
                temporaryDirectory.resolve("field-capabilities.json").toFile().isFile()
        );

        List<FieldDefinition> queryable = registry.getQueryableFields(module);
        assertFalse(contains(queryable, "FBadOne"));
        assertFalse(contains(queryable, "FBadTwo"));
        assertTrue(contains(queryable, "FGoodOne"));
    }

    private boolean contains(List<FieldDefinition> fields, String key) {
        for (FieldDefinition field : fields) {
            if (key.equals(field.getKey())) {
                return true;
            }
        }
        return false;
    }

    private ModuleDefinition module() {
        List<FieldDefinition> fields = Arrays.asList(
                new FieldDefinition("FNumber", "编码", "text", true),
                new FieldDefinition("FName", "名称", "text", true),
                new FieldDefinition("FGoodOne", "有效字段一", "text", true),
                new FieldDefinition("FBadOne", "无效字段一", "text", true),
                new FieldDefinition("FGoodTwo", "有效字段二", "text", true),
                new FieldDefinition("FBadTwo", "无效字段二", "text", true)
        );
        return new ModuleDefinition(
                "materials",
                "物料",
                "BD_MATERIAL",
                "FMATERIALID",
                "FNumber",
                "FName",
                "物料编码 / 名称",
                "物料名称",
                "请输入物料编码",
                fields
        );
    }

    private static class RejectingFieldGateway implements KingdeeGateway {

        private final List<String> invalidFields;

        private RejectingFieldGateway(List<String> invalidFields) {
            this.invalidFields = new ArrayList<String>(invalidFields);
        }

        @Override
        public boolean checkAuthentication() {
            return true;
        }

        @Override
        public List<List<Object>> executeBillQuery(
                ModuleDefinition module,
                List<String> fieldKeys,
                String filterString,
                int limit
        ) {
            for (String invalidField : invalidFields) {
                if (fieldKeys.contains(invalidField)) {
                    throw new KingdeeFieldException(
                            "invalid field: " + invalidField,
                            new IllegalArgumentException(invalidField)
                    );
                }
            }
            return Collections.emptyList();
        }
    }
}
