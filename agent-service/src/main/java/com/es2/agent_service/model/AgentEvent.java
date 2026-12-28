package com.es2.agent_service.model;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record AgentEvent(
        UUID eventId,
        String correlationId,
        UUID conversationId,
        UUID userId,
        String sourceService,
        String type,
        Instant timestamp,
        Map<String, Object> metadata) {
}
