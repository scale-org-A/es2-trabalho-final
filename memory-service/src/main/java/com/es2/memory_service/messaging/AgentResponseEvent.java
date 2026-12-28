package com.es2.memory_service.messaging;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record AgentResponseEvent(
        UUID eventId,
        String correlationId,
        UUID conversationId,
        UUID userId,
        String sourceService,
        String type,
        Instant timestamp,
        Map<String, Object> metadata) {
}
