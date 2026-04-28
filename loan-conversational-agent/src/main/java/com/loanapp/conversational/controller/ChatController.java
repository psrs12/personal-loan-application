package com.loanapp.conversational.controller;

import com.loanapp.conversational.service.ConversationService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/chat")
public class ChatController {

    private final ConversationService service;

    public ChatController(ConversationService service) {
        this.service = service;
    }

    @PostMapping("/start")
    public ResponseEntity<Map<String, String>> startSession(
            @RequestParam(defaultValue = "WEB") String channel) {
        String sessionId = UUID.randomUUID().toString();
        var session = service.getOrCreateSession(sessionId, channel);
        String greeting = service.processMessage(sessionId, "");
        return ResponseEntity.ok(Map.of("sessionId", sessionId, "message", greeting));
    }

    @PostMapping("/message")
    public ResponseEntity<Map<String, String>> sendMessage(
            @RequestBody Map<String, String> body) {
        String sessionId = body.get("sessionId");
        String message = body.get("message");
        String response = service.processMessage(sessionId, message);
        return ResponseEntity.ok(Map.of("response", response));
    }
}
