package com.haiying.kingdee.chat;

import com.haiying.kingdee.module.FieldDefinition;
import com.haiying.kingdee.module.ModuleDefinition;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
@ConditionalOnProperty(name = "qwen.mock.enabled", havingValue = "true")
public class MockMaterialQueryPlanner implements MaterialQueryPlanner {

    private static final Pattern BRAND = Pattern.compile(
            "牌号\\s*(?:为|是|等于|=|：|:)?\\s*[‘’“”\\\"']?([A-Za-z0-9._/+\\-]+)"
    );
    private static final Pattern CODE = Pattern.compile(
            "(?:物料)?编码\\s*(?:为|是|等于|=|：|:)?\\s*[‘’“”\\\"']?([A-Za-z0-9._/+\\-]+)"
    );
    private static final Pattern STANDARD = Pattern.compile(
            "规范号\\s*(?:为|是|等于|=|：|:)?\\s*[‘“\\\"']?(.+?)(?=\\s*的(?:物料|材料)|[，,。；;’”\\\"']|$)"
    );
    private static final Pattern NAME_CONTAINS = Pattern.compile(
            "名称(?:里|中)?(?:带|包含|含有)\\s*[‘“\\\"']?([^，,。；;的’”\\\"']+)"
    );

    @Override
    public MaterialQueryPlan plan(
            String message,
            MaterialQueryPlan previousPlan,
            ModuleDefinition module
    ) {
        String text = message == null ? "" : message.trim();
        boolean refinement = previousPlan != null && (
                text.startsWith("只") || text.startsWith("再")
                        || text.startsWith("其中") || text.contains("名称里")
        );
        MaterialQueryPlan plan = refinement
                ? previousPlan.copy() : emptyPlan();
        boolean recognized = false;

        recognized |= addMatch(plan, text, BRAND, "F_zjk_paihao", "EQ");
        recognized |= addMatch(plan, text, CODE, "FNumber", "EQ");
        recognized |= addMatch(plan, text, STANDARD, "F_zjk_gfh", "EQ");
        recognized |= addMatch(plan, text, NAME_CONTAINS, "FName", "CONTAINS");

        if (text.contains("已审核")) {
            addCondition(plan, "FDocumentStatus", "EQ", "已审核");
            recognized = true;
        } else if (text.contains("审核中")) {
            addCondition(plan, "FDocumentStatus", "EQ", "审核中");
            recognized = true;
        } else if (text.contains("重新审核")) {
            addCondition(plan, "FDocumentStatus", "EQ", "重新审核");
            recognized = true;
        } else if (text.contains("暂存")) {
            addCondition(plan, "FDocumentStatus", "EQ", "暂存");
            recognized = true;
        } else if (text.contains("创建状态")) {
            addCondition(plan, "FDocumentStatus", "EQ", "创建");
            recognized = true;
        }

        if (text.contains("详情") || text.contains("全部字段")) {
            List<String> allFields = new ArrayList<String>();
            for (FieldDefinition field : module.getFields()) {
                allFields.add(field.getKey());
            }
            plan.setSelectFields(allFields);
            recognized = true;
        }
        if (text.contains("一条") || text.contains("1条")) {
            plan.setLimit(1);
        }
        if (!recognized && (text.contains("所有物料") || text.contains("全部物料"))) {
            recognized = true;
        }
        if (!recognized) {
            MaterialQueryPlan clarification = new MaterialQueryPlan();
            clarification.setAction("CLARIFY");
            clarification.setClarificationQuestion(
                    "请告诉我要按哪个条件查询，例如牌号、规范号、物料编码、名称或数据状态。"
            );
            return clarification;
        }
        return plan;
    }

    private MaterialQueryPlan emptyPlan() {
        MaterialQueryPlan plan = new MaterialQueryPlan();
        plan.setAction("SEARCH");
        plan.setLogic("AND");
        plan.setConditions(new ArrayList<QueryCondition>());
        plan.setSelectFields(new ArrayList<String>());
        plan.setLimit(50);
        return plan;
    }

    private boolean addMatch(
            MaterialQueryPlan plan,
            String text,
            Pattern pattern,
            String field,
            String operator
    ) {
        Matcher matcher = pattern.matcher(text);
        if (!matcher.find()) {
            return false;
        }
        addCondition(plan, field, operator, matcher.group(1).trim());
        return true;
    }

    private void addCondition(
            MaterialQueryPlan plan,
            String field,
            String operator,
            String value
    ) {
        List<QueryCondition> conditions = plan.getConditions();
        if (conditions == null) {
            conditions = new ArrayList<QueryCondition>();
            plan.setConditions(conditions);
        }
        for (int index = conditions.size() - 1; index >= 0; index--) {
            if (field.equals(conditions.get(index).getField())) {
                conditions.remove(index);
            }
        }
        conditions.add(new QueryCondition(field, operator, value));
    }
}
