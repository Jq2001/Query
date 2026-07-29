package com.haiying.kingdee.web;

import com.haiying.kingdee.chat.MaterialChatService;
import com.haiying.kingdee.dto.ChatRequest;
import com.haiying.kingdee.dto.ChatResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final MaterialChatService chatService;

    public ChatController(MaterialChatService chatService) {
        this.chatService = chatService;
    }

    @PostMapping("/messages")
    public ChatResponse message(@Valid @RequestBody ChatRequest request) {
        return chatService.chat(request);
    }

    @DeleteMapping("/conversations/{conversationId}")
    public ResponseEntity<Void> reset(@PathVariable String conversationId) {
        chatService.reset(conversationId);
        return ResponseEntity.noContent().build();
    }
}
