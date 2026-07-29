package com.haiying.kingdee.chat;

import com.haiying.kingdee.config.ModuleProperties;
import com.haiying.kingdee.dto.ChatColumn;
import com.haiying.kingdee.dto.ChatRequest;
import com.haiying.kingdee.dto.ChatResponse;
import com.haiying.kingdee.module.ModuleDefinition;
import com.haiying.kingdee.module.ModuleRegistry;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class MaterialChatServiceTest {

    @Test
    void keepsPreviousConditionsForFollowUp() {
        MaterialChatService service = mockService();

        ChatResponse first = service.chat(request(
                null, "查询牌号为 LTP220、数据状态为已审核的物料"
        ));
        ChatResponse followUp = service.chat(request(
                first.getConversationId(), "只看名称里带‘厚’的那一条"
        ));

        assertThat(first.getRecords()).hasSize(2);
        assertThat(followUp.getRecords()).hasSize(1);
        assertThat(followUp.getRecords().get(0).get("FName"))
                .asString().contains("厚");
    }

    @Test
    void recognizesStandardNumberWithChineseSentenceSuffix() {
        ChatResponse response = mockService().chat(request(
                null, "规范号为 HB6826-33285 的物料有哪些"
        ));

        assertThat(response.getRecords()).hasSize(1);
        assertThat(response.getRecords().get(0).get("FNumber"))
                .isEqualTo("100101010100007");
    }

    @Test
    void loadsNextPageFromPreviousPlan() {
        ModuleRegistry registry = new ModuleRegistry(properties());
        MaterialQueryPlanner planner = new MaterialQueryPlanner() {
            @Override
            public MaterialQueryPlan plan(
                    String message,
                    MaterialQueryPlan previousPlan,
                    ModuleDefinition module
            ) {
                MaterialQueryPlan plan = new MaterialQueryPlan();
                plan.setAction("SEARCH");
                plan.setLogic("AND");
                plan.setConditions(new ArrayList<QueryCondition>());
                plan.setSelectFields(new ArrayList<String>());
                plan.setLimit(50);
                return plan;
            }
        };
        MaterialSearchService search = new MaterialSearchService() {
            @Override
            public MaterialSearchResult search(
                    ModuleDefinition module,
                    MaterialQueryPlan plan,
                    int offset
            ) {
                int count = offset == 0 ? 50 : 1;
                List<Map<String, Object>> records =
                        new ArrayList<Map<String, Object>>();
                for (int index = 0; index < count; index++) {
                    Map<String, Object> row = new LinkedHashMap<String, Object>();
                    row.put("FNumber", "M-" + (offset + index + 1));
                    records.add(row);
                }
                return new MaterialSearchResult(
                        Arrays.asList(new ChatColumn("FNumber", "编码", "text")),
                        records,
                        offset == 0,
                        "MOCK"
                );
            }
        };
        MaterialChatService service = new MaterialChatService(
                registry,
                planner,
                new MaterialQueryPlanValidator(new MaterialValueNormalizer()),
                search,
                new ChatSessionStore(30, 100)
        );

        ChatResponse first = service.chat(request(null, "查询全部物料"));
        ChatResponse more = service.chat(request(first.getConversationId(), "加载更多"));

        assertThat(first.getRecords()).hasSize(50);
        assertThat(first.isHasMore()).isTrue();
        assertThat(more.getRecords()).hasSize(1);
        assertThat(more.getRecords().get(0).get("FNumber")).isEqualTo("M-51");
        assertThat(more.isHasMore()).isFalse();
    }

    private ChatRequest request(String conversationId, String message) {
        ChatRequest request = new ChatRequest();
        request.setConversationId(conversationId);
        request.setMessage(message);
        return request;
    }

    private MaterialChatService mockService() {
        return new MaterialChatService(
                new ModuleRegistry(properties()),
                new MockMaterialQueryPlanner(),
                new MaterialQueryPlanValidator(new MaterialValueNormalizer()),
                new MockMaterialSearchService(),
                new ChatSessionStore(30, 100)
        );
    }

    private ModuleProperties properties() {
        ModuleProperties properties = new ModuleProperties();
        ModuleProperties.Module module = new ModuleProperties.Module();
        module.setKey("materials");
        module.setLabel("物料");
        module.setFormId("BD_MATERIAL");
        module.setIdField("FMATERIALID");
        module.setCodeField("FNumber");
        module.setNameField("FName");
        module.setFields(new ArrayList<ModuleProperties.Field>());
        addField(module, "FNumber", "编码", "text");
        addField(module, "FName", "名称", "text");
        addField(module, "F_zjk_paihao", "牌号", "text");
        addField(module, "F_zjk_gfh", "规范号", "text");
        addField(module, "FDocumentStatus", "数据状态", "status");
        properties.setModules(Arrays.asList(module));
        return properties;
    }

    private void addField(
            ModuleProperties.Module module,
            String key,
            String label,
            String type
    ) {
        ModuleProperties.Field field = new ModuleProperties.Field();
        field.setKey(key);
        field.setLabel(label);
        field.setType(type);
        module.getFields().add(field);
    }
}
