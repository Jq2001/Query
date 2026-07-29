package com.haiying.kingdee.chat;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.haiying.kingdee.exception.AiServiceException;
import com.haiying.kingdee.module.FieldDefinition;
import com.haiying.kingdee.module.ModuleDefinition;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "qwen.mock.enabled", havingValue = "false", matchIfMissing = true)
public class QwenMaterialQueryPlanner implements MaterialQueryPlanner {

    private final QwenChatClient client;
    private final ObjectMapper objectMapper;

    public QwenMaterialQueryPlanner(QwenChatClient client, ObjectMapper objectMapper) {
        this.client = client;
        this.objectMapper = objectMapper;
    }

    @Override
    public MaterialQueryPlan plan(
            String message,
            MaterialQueryPlan previousPlan,
            ModuleDefinition module
    ) {
        String content = client.complete(systemPrompt(module), userPrompt(message, previousPlan));
        try {
            return objectMapper.readValue(firstJsonObject(content), MaterialQueryPlan.class);
        } catch (Exception exception) {
            throw new AiServiceException("千问返回的查询计划格式不正确", exception);
        }
    }

    private String systemPrompt(ModuleDefinition module) {
        StringBuilder prompt = new StringBuilder();
        prompt.append("任务：把物料查询问题转换成一个严格JSON对象；禁止解释、Markdown、SQL和FilterString。\n")
                .append("格式：{\"action\":\"SEARCH|CLARIFY\",\"logic\":\"AND|OR\",\"conditions\":[{\"field\":\"key\",\"operator\":\"EQ\",\"value\":\"值\"}],\"selectFields\":[],\"limit\":50,\"clarificationQuestion\":null}\n")
                .append("规则：文本运算符=EQ,NE,CONTAINS,STARTS_WITH,IN；数字再支持GT,GTE,LT,LTE,BETWEEN。")
                .append("条件不明用CLARIFY；未指定展示字段则selectFields=[]；追问必须合并上一计划并返回完整计划；最多8个条件、50条。")
                .append("状态使用业务中文值。字段(key=名称:type)：\n");
        for (FieldDefinition field : module.getFields()) {
            prompt.append(field.getKey()).append('=')
                    .append(field.getLabel()).append(':')
                    .append(field.getType()).append(';');
        }
        prompt.append("\n枚举：数据状态=创建/审核中/已审核/重新审核/暂存；禁用状态和布尔字段=是/否。");
        return prompt.toString();
    }

    private String userPrompt(String message, MaterialQueryPlan previousPlan) {
        String previous = "无";
        if (previousPlan != null) {
            try {
                previous = objectMapper.writeValueAsString(previousPlan);
            } catch (JsonProcessingException exception) {
                throw new AiServiceException("无法生成连续追问上下文", exception);
            }
        }
        if (previousPlan == null) {
            return "问题：" + message.trim();
        }
        return "上一计划：" + previous + "\n追问：" + message.trim();
    }

    static String firstJsonObject(String content) {
        int start = content.indexOf('{');
        if (start < 0) {
            throw new IllegalArgumentException("未找到JSON对象");
        }
        int depth = 0;
        boolean quoted = false;
        boolean escaped = false;
        for (int index = start; index < content.length(); index++) {
            char current = content.charAt(index);
            if (quoted) {
                if (escaped) {
                    escaped = false;
                } else if (current == '\\') {
                    escaped = true;
                } else if (current == '"') {
                    quoted = false;
                }
                continue;
            }
            if (current == '"') {
                quoted = true;
            } else if (current == '{') {
                depth++;
            } else if (current == '}') {
                depth--;
                if (depth == 0) {
                    return content.substring(start, index + 1);
                }
            }
        }
        throw new IllegalArgumentException("JSON对象不完整");
    }
}
