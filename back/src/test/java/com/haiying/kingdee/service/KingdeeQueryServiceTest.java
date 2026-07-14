package com.haiying.kingdee.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.haiying.kingdee.dto.RecordResponse;
import com.haiying.kingdee.exception.KingdeeFieldException;
import com.haiying.kingdee.gateway.KingdeeGateway;
import com.haiying.kingdee.module.FieldDefinition;
import com.haiying.kingdee.module.ModuleDefinition;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KingdeeQueryServiceTest {

    @TempDir
    Path temporaryDirectory;

    @Test
    void deduplicatesBatchAndUsesRecordCache() {
        RecordingGateway gateway = new RecordingGateway();
        FieldCapabilityRegistry registry = new FieldCapabilityRegistry(
                new ObjectMapper(),
                temporaryDirectory.resolve("field-capabilities.json").toString()
        );
        QueryCache queryCache = new QueryCache(20, 100, 120, 100);
        KingdeeQueryService service = new KingdeeQueryService(
                gateway,
                registry,
                new FieldValidationService(gateway, registry, queryCache),
                new MaterialCodeNormalizer(200),
                queryCache,
                30
        );

        List<RecordResponse> first = service.records(
                module(),
                Arrays.asList(" 100002 ", "100001", "100002")
        );
        List<RecordResponse> second = service.records(
                module(),
                Arrays.asList("100002", "100001")
        );

        assertEquals(2, first.size());
        assertEquals(2, second.size());
        assertEquals("100002", first.get(0).getFields().get("FNumber"));
        assertEquals("100001", first.get(1).getFields().get("FNumber"));
        assertEquals(1, gateway.executeCount);
    }

    @Test
    void validatesInvalidFieldsAndRetriesDetailQueryOnce() {
        InvalidFieldGateway gateway = new InvalidFieldGateway();
        FieldCapabilityRegistry registry = new FieldCapabilityRegistry(
                new ObjectMapper(),
                temporaryDirectory.resolve("invalid-field-capabilities.json").toString()
        );
        QueryCache queryCache = new QueryCache(20, 100, 120, 100);
        KingdeeQueryService service = new KingdeeQueryService(
                gateway,
                registry,
                new FieldValidationService(gateway, registry, queryCache),
                new MaterialCodeNormalizer(200),
                queryCache,
                30
        );

        List<RecordResponse> records = service.records(
                moduleWithInvalidField(),
                Arrays.asList("100001")
        );

        assertEquals(1, records.size());
        assertEquals("物料一", records.get(0).getFields().get("FName"));
        assertEquals(null, records.get(0).getFields().get("FInvalidField"));
        assertTrue(registry.getSnapshot(moduleWithInvalidField())
                .getInvalidFields().contains("FInvalidField"));
        assertTrue(gateway.successfulDetailQuery);
    }

    private ModuleDefinition module() {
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
                Arrays.asList(
                        new FieldDefinition("FNumber", "编码", "text", true),
                        new FieldDefinition("FName", "名称", "text", true)
                )
        );
    }

    private ModuleDefinition moduleWithInvalidField() {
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
                Arrays.asList(
                        new FieldDefinition("FNumber", "编码", "text", true),
                        new FieldDefinition("FName", "名称", "text", true),
                        new FieldDefinition(
                                "FInvalidField",
                                "无效测试字段",
                                "boolean",
                                true
                        )
                )
        );
    }

    private static class RecordingGateway implements KingdeeGateway {

        private int executeCount;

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
            executeCount++;
            List<List<Object>> rows = new ArrayList<List<Object>>();
            if (filterString.contains("100002")) {
                rows.add(Arrays.<Object>asList("2", "100002", "物料二"));
            }
            if (filterString.contains("100001")) {
                rows.add(Arrays.<Object>asList("1", "100001", "物料一"));
            }
            return rows;
        }
    }

    private static class InvalidFieldGateway implements KingdeeGateway {

        private boolean successfulDetailQuery;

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
            if (fieldKeys.contains("FInvalidField")) {
                throw new KingdeeFieldException(
                        "元数据中标识为FInvalidField的字段不存在",
                        null
                );
            }
            if (filterString.contains("100001")) {
                successfulDetailQuery = true;
                return Arrays.<List<Object>>asList(
                        Arrays.<Object>asList("1", "100001", "物料一")
                );
            }
            return new ArrayList<List<Object>>();
        }
    }
}
