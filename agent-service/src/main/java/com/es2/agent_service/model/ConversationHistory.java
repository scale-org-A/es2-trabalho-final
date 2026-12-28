package com.es2.agent_service.model;

import java.util.List;
import java.util.UUID;

public record ConversationHistory(
        UUID conversationId,
        List<ConversationMessage> messages) {
}
