package com.es2.agent_service.controller;

import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.es2.agent_service.dto.AgentChatResponse;
import com.es2.agent_service.dto.ChatRequest;
import com.es2.agent_service.service.AgentChatService;

import jakarta.validation.Valid;

@RestController
@Validated
@RequestMapping("/v1/agents")
public class AgentController {

    private final AgentChatService agentChatService;

    public AgentController(AgentChatService agentChatService) {
        this.agentChatService = agentChatService;
    }

    @PostMapping("/chat")
    public ResponseEntity<AgentChatResponse> chat(
            @RequestHeader(value = "X-Correlation-Id", required = false) String correlationId,
            @RequestHeader(value = "X-User-Id", required = false) String userIdHeader,
            @Valid @RequestBody ChatRequest request) {

        ChatRequest normalizedRequest = request;
        if (userIdHeader != null && !userIdHeader.isBlank()) {
            normalizedRequest = request.withUserId(UUID.fromString(userIdHeader));
        }

        AgentChatResponse response = agentChatService.chat(normalizedRequest, correlationId);
        return ResponseEntity.ok(response);
    }
}
