package com.loanapp.conversational.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.loanapp.conversational.service.ConversationService;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.util.Map;
import java.util.UUID;

@Component
public class ChatWebSocketHandler extends TextWebSocketHandler {

    private final ConversationService service;
    private final ObjectMapper mapper = new ObjectMapper();

    public ChatWebSocketHandler(ConversationService service) {
        this.service = service;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession wsSession) throws Exception {
        String sessionId = UUID.randomUUID().toString();
        wsSession.getAttributes().put("sessionId", sessionId);
        service.getOrCreateSession(sessionId, "WEBSOCKET");
        String greeting = service.processMessage(sessionId, "");
        wsSession.sendMessage(new TextMessage(mapper.writeValueAsString(
                Map.of("sessionId", sessionId, "message", greeting))));
    }

    @Override
    protected void handleTextMessage(WebSocketSession wsSession, TextMessage message) throws Exception {
        String sessionId = (String) wsSession.getAttributes().get("sessionId");
        var input = mapper.readTree(message.getPayload());
        String userMsg = input.has("message") ? input.get("message").asText() : "";
        String response = service.processMessage(sessionId, userMsg);
        wsSession.sendMessage(new TextMessage(mapper.writeValueAsString(
                Map.of("response", response))));
    }
}
