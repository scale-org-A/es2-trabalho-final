package com.es2.agent_service.model;

import java.time.Instant;

public record ConversationMessage(
        String role,
        String content,
        Instant timestamp) {
}
