package com.es2.memory_service.service;

import java.time.LocalDateTime;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.es2.memory_service.messaging.AgentResponseEvent;
import com.es2.memory_service.model.ConsumedEvent;
import com.es2.memory_service.repository.ConsumedEventRepository;

@Service
public class AgentContextService {

    private final ConversationService conversationService;
    private final MessageService messageService;
    private final ConsumedEventRepository consumedEventRepository;

    public AgentContextService(
            ConversationService conversationService,
            MessageService messageService,
            ConsumedEventRepository consumedEventRepository) {
        this.conversationService = conversationService;
        this.messageService = messageService;
        this.consumedEventRepository = consumedEventRepository;
    }

    @Transactional
    public void save(AgentResponseEvent event) {
        if (consumedEventRepository.existsById(event.eventId())) {
            return;
        }

        String userMessage = requiredMetadata(event, "userMessage");
        String assistantMessage = requiredMetadata(event, "assistantMessage");

        conversationService.getOrCreateConversation(event.conversationId(), event.userId().toString());
        messageService.addMessage(event.conversationId(), "USER", userMessage);
        messageService.addMessage(event.conversationId(), "ASSISTANT", assistantMessage);
        consumedEventRepository.save(new ConsumedEvent(event.eventId(), LocalDateTime.now()));
    }

    private String requiredMetadata(AgentResponseEvent event, String key) {
        Object value = event.metadata() == null ? null : event.metadata().get(key);
        if (!(value instanceof String text) || text.isBlank()) {
            throw new IllegalArgumentException("Evento sem metadado obrigatório: " + key);
        }
        return text;
    }
}
