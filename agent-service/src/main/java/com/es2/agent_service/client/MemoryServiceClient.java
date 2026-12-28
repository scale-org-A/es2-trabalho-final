package com.es2.agent_service.client;

import java.util.UUID;

import com.es2.agent_service.model.ConversationHistory;

public interface MemoryServiceClient {

    ConversationHistory getConversation(UUID conversationId, UUID userId, String correlationId);

    void appendMessage(UUID conversationId, UUID userId, String role, String content, String correlationId);
}
