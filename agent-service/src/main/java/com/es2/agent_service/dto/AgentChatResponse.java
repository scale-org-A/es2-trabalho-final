package com.es2.agent_service.dto;

import java.util.List;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record AgentChatResponse(
        UUID conversationId,
        String answer,
        boolean degraded,
        String errorCode,
        List<AgentStep> steps) {
}
