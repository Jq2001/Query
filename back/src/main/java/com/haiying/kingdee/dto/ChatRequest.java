package com.haiying.kingdee.dto;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

public class ChatRequest {

    private String conversationId;

    @NotBlank(message = "请输入要查询的内容")
    @Size(max = 500, message = "单次提问不能超过500个字符")
    private String message;

    public String getConversationId() {
        return conversationId;
    }

    public void setConversationId(String conversationId) {
        this.conversationId = conversationId;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
