package com.es2.agent_service.client.fake;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

import org.springframework.stereotype.Component;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import com.es2.agent_service.client.MemoryServiceClient;
import com.es2.agent_service.model.ConversationHistory;
import com.es2.agent_service.model.ConversationMessage;

@Component
@ConditionalOnProperty(name = "agent.use-mocks", havingValue = "true", matchIfMissing = true)
public class FakeMemoryServiceClient implements MemoryServiceClient {

    private final ConcurrentHashMap<UUID, CopyOnWriteArrayList<ConversationMessage>> messagesByConversation =
            new ConcurrentHashMap<>();

    @Override
    public ConversationHistory getConversation(UUID conversationId, UUID userId, String correlationId) {
        List<ConversationMessage> messages = messagesByConversation.computeIfAbsent(
                conversationId,
                ignored -> new CopyOnWriteArrayList<>());

        return new ConversationHistory(conversationId, List.copyOf(messages));
    }

    @Override
    public void appendMessage(UUID conversationId, UUID userId, String role, String content, String correlationId) {
        messagesByConversation.computeIfAbsent(
                conversationId,
                ignored -> new CopyOnWriteArrayList<>())
                .add(new ConversationMessage(role, content, Instant.now()));
    }
}
