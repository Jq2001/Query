package com.haiying.kingdee.service;

import com.haiying.kingdee.dto.RecordResponse;
import com.haiying.kingdee.dto.SuggestionResponse;
import com.haiying.kingdee.module.FieldDefinition;
import com.haiying.kingdee.module.ModuleDefinition;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
@ConditionalOnProperty(name = "kingdee.mock.enabled", havingValue = "true")
public class MockQueryService implements QueryService {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(MockQueryService.class);

    private final List<MockMaterial> materials;

    public MockQueryService() {
        this.materials = Collections.unmodifiableList(createMaterials());
    }

    @Override
    public boolean checkAuthentication() {
        LOGGER.info("mock_auth_check success=true");
        return true;
    }

    @Override
    public List<SuggestionResponse> suggestions(
            ModuleDefinition module,
            String query,
            int requestedLimit
    ) {
        int limit = Math.max(1, Math.min(requestedLimit, 10));
        String keyword = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        List<SuggestionResponse> result = new ArrayList<SuggestionResponse>();
        for (MockMaterial material : materials) {
            if (matches(material, keyword)) {
                result.add(new SuggestionResponse(
                        material.id,
                        material.code,
                        material.name
                ));
                if (result.size() >= limit) {
                    break;
                }
            }
        }
        LOGGER.info(
                "mock_material_suggestions module={} keyword={} limit={} rowCount={}",
                module.getKey(),
                query,
                limit,
                result.size()
        );
        return result;
    }

    @Override
    public List<RecordResponse> records(ModuleDefinition module, List<String> codes) {
        List<RecordResponse> result = new ArrayList<RecordResponse>();
        if (codes == null || codes.isEmpty()) {
            return result;
        }

        Map<String, MockMaterial> materialsByCode =
                new LinkedHashMap<String, MockMaterial>();
        for (MockMaterial material : materials) {
            materialsByCode.put(material.code, material);
        }

        for (String code : codes) {
            MockMaterial material = materialsByCode.get(code);
            if (material != null) {
                result.add(new RecordResponse(
                        material.id,
                        visibleFields(module, material.fields)
                ));
            }
        }

        LOGGER.info(
                "mock_material_records module={} requested={} rowCount={}",
                module.getKey(),
                codes.size(),
                result.size()
        );
        return result;
    }

    private boolean matches(MockMaterial material, String keyword) {
        if (keyword.isEmpty()) {
            return false;
        }
        return material.code.toLowerCase(Locale.ROOT).contains(keyword)
                || material.name.toLowerCase(Locale.ROOT).contains(keyword)
                || stringValue(material.fields.get("FSpecification"))
                .toLowerCase(Locale.ROOT)
                .contains(keyword);
    }

    private Map<String, Object> visibleFields(
            ModuleDefinition module,
            Map<String, Object> source
    ) {
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        for (FieldDefinition field : module.getFields()) {
            result.put(field.getKey(), source.get(field.getKey()));
        }
        return result;
    }

    private String stringValue(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private List<MockMaterial> createMaterials() {
        List<MockMaterial> result = new ArrayList<MockMaterial>();
        result.add(material(
                "100001",
                "100101010100001",
                "X850鲁机树脂光学纤维预浸料",
                "碳纤维", "原材料", "预浸料库", "X850", "MTO", "5382C36001G70F83",
                "X850", "C", "CMS-CP-301", "A", "1", "平方米", "Y", "",
                "I型2类3K-70", "Y", "Y", "任姜菁", "Y", "N", "平方米",
                "原材料采购申请", "1", "0", 0, 0, "原材料采购中", "冒海锋", "1",
                0, "N", "Y", "默认时间系数", "默认负荷系数"
        ));
        result.add(material(
                "100002",
                "100101010100002",
                "中温固化E40环氧树脂玻璃纤维织物预浸料",
                "玻璃纤维", "原材料", "预浸料库", "E40", "MTO", "",
                "E40", "C", "CMS-CP-324", "A", "1", "平方米", "Y", "ES78/E40",
                "35型2类190级", "Y", "Y", "吴翰彬", "Y", "N", "平方米",
                "原材料采购申请", "1", "0", 0, 0, "原材料采购中", "冒海锋", "1",
                0, "N", "Y", "默认时间系数", "默认负荷系数"
        ));
        result.add(material(
                "100003",
                "100101010100003",
                "LTP220低温快速固化模具预浸料（薄）",
                "碳纤维", "原材料辅料", "预浸料库", "LTP220", "MTO", "",
                "LTP220", "C", "临时规范B", "A", "1", "平方米", "Y", "",
                "I型1类B级", "Y", "Y", "冒海锋", "Y", "N", "平方米",
                "原材料采购申请", "1", "0", 0, 0, "标准采购申请", "冒海锋", "1",
                0, "N", "Y", "默认时间系数", "默认负荷系数"
        ));
        result.add(material(
                "100004",
                "100101010100004",
                "LTP220低温快速固化模具预浸料（厚）",
                "碳纤维", "原材料辅料", "预浸料库", "LTP220", "MTO", "",
                "LTP220", "C", "临时规范B", "A", "1", "平方米", "Y", "",
                "I型1类B级", "Y", "Y", "冒海锋", "Y", "N", "平方米",
                "原材料采购申请", "1", "0", 0, 0, "标准采购申请", "冒海锋", "1",
                0, "N", "Y", "默认时间系数", "默认负荷系数"
        ));
        result.add(material(
                "100005",
                "100101010100005",
                "碳纤维干织物",
                "碳纤维", "原材料", "常温主辅料库", "GW3052", "MTO", "",
                "GW3052", "C", "Q/WTX 008A-2022", "A", "1", "平方米", "Y", "",
                "", "N", "Y", "任姜菁", "Y", "N", "平方米",
                "原材料采购申请", "1", "0", 0, 0, "原材料采购中", "冒海锋", "1",
                0, "N", "Y", "默认时间系数", "默认负荷系数"
        ));
        result.add(material(
                "100006",
                "100101010100006",
                "高温固化型预浸料",
                "碳纤维", "原材料辅料", "预浸料库", "HWP-BZ03", "MTO", "",
                "HWP-BZ03", "C", "HB 7736-2004", "A", "1", "平方米", "N", "",
                "", "Y", "Y", "吴翰彬", "Y", "N", "平方米",
                "原材料采购申请", "1", "0", 0, 0, "原材料采购中", "冒海锋", "1",
                0, "N", "Y", "默认时间系数", "默认负荷系数"
        ));
        result.add(material(
                "100007",
                "100101010100007",
                "碳纤维T300级织物预浸料",
                "碳纤维", "原材料", "预浸料库", "T300", "MTO", "",
                "T300", "C", "HB6826-33285", "A", "1", "平方米", "N", "",
                "", "N", "N", "孙龙港", "N", "N", "平方米",
                "原材料采购申请", "1", "0", 0, 0, "原材料采购中", "李明", "1",
                0, "N", "Y", "默认时间系数", "默认负荷系数"
        ));
        result.add(material(
                "100008",
                "100101010100008",
                "碳纤维T800级单向带预浸料",
                "碳纤维", "原材料", "预浸料库", "T800", "MTO", "",
                "T800", "C", "HB6826-30193", "A", "1", "平方米", "N", "",
                "", "N", "N", "孙龙港", "N", "N", "平方米",
                "原材料采购申请", "1", "0", 0, 0, "原材料采购中", "李明", "1",
                0, "N", "Y", "默认时间系数", "默认负荷系数"
        ));
        return result;
    }

    private MockMaterial material(
            String id,
            String code,
            String name,
            String group,
            String category,
            String stock,
            String specification,
            String manufactureStrategy,
            String partNo,
            String brandNo,
            String documentStatus,
            String standardNo,
            String forbidStatus,
            String erpClass,
            String baseUnit,
            String used,
            String equivalentPartNo,
            String modelLevel,
            String momManaged,
            String certificateRequired,
            String creator,
            String inStock,
            String cleanUp,
            String purchaseUnit,
            String purchaseType,
            String planningStrategy,
            String orderPolicy,
            Integer fixLeadTime,
            Integer varLeadTime,
            String planGroup,
            String planner,
            String planMode,
            Integer safeStock,
            String allowPartDelay,
            String allowPartAhead,
            String timeFactor,
            String qtyFactor
    ) {
        Map<String, Object> fields = new LinkedHashMap<String, Object>();
        fields.put("FNumber", code);
        fields.put("FName", name);
        fields.put("FMaterialGroup.FName", group);
        fields.put("FCategoryID.FName", category);
        fields.put("FStockId.FName", stock);
        fields.put("FSpecification", specification);
        fields.put("FMfgPolicyId.FName", manufactureStrategy);
        fields.put("F_zjk_jianhao", partNo);
        fields.put("F_zjk_paihao", brandNo);
        fields.put("FDocumentStatus", documentStatus);
        fields.put("F_zjk_gfh", standardNo);
        fields.put("FForbidStatus", forbidStatus);
        fields.put("FErpClsID", erpClass);
        fields.put("FBaseUnitId.FName", baseUnit);
        fields.put("FRefStatus", used);
        fields.put("F_zjk_dxjh", equivalentPartNo);
        fields.put("F_zjk_xlji", modelLevel);
        fields.put("F_zjk_sfzmomgl", momManaged);
        fields.put("F_zjk_sfxyfy", certificateRequired);
        fields.put("FCreatorId.FName", creator);
        fields.put("F_zjk_sfrk", inStock);
        fields.put("F_zjk_sfyc", cleanUp);
        fields.put("FPurchaseUnitId.FName", purchaseUnit);
        fields.put("FPOBillTypeId.FName", purchaseType);
        fields.put("FPlanningStrategy", planningStrategy);
        fields.put("FOrderPolicy", orderPolicy);
        fields.put("FFixLeadTime", fixLeadTime);
        fields.put("FVarLeadTime", varLeadTime);
        fields.put("FPlanGroupId.FName", planGroup);
        fields.put("FPlanerID.FName", planner);
        fields.put("FPlanMode", planMode);
        fields.put("FSafeStock", safeStock);
        fields.put("FAllowPartDelay", allowPartDelay);
        fields.put("FAllowPartAhead", allowPartAhead);
        fields.put("FTimeFactorId.FName", timeFactor);
        fields.put("FQtyFactorId.FName", qtyFactor);
        return new MockMaterial(id, code, name, fields);
    }

    private static class MockMaterial {

        private final String id;
        private final String code;
        private final String name;
        private final Map<String, Object> fields;

        private MockMaterial(
                String id,
                String code,
                String name,
                Map<String, Object> fields
        ) {
            this.id = id;
            this.code = code;
            this.name = name;
            this.fields = fields;
        }
    }
}
