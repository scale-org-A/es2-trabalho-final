package com.es2.memory_service.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.es2.memory_service.model.Conversation;
import com.es2.memory_service.repository.ConversationRepository;

@Service
public class ConversationService {

    private final ConversationRepository repository;

    public ConversationService(
            ConversationRepository repository) {

        this.repository = repository;
    }

    public Conversation createConversation(
            String userId) {

        Conversation conversation =
                Conversation.builder()
                        .userId(userId)
                        .createdAt(LocalDateTime.now())
                        .build();

        return repository.save(conversation);
    }

    public Conversation getOrCreateConversation(
            UUID conversationId,
            String userId) {

        return repository
                .findById(conversationId)
                .orElseGet(() -> {

                    Conversation conversation =
                            Conversation.builder()
                                    .id(conversationId)
                                    .userId(userId)
                                    .createdAt(LocalDateTime.now())
                                    .build();

                    return repository.save(conversation);
                });
    }

    public List<Conversation> getAll() {
        return repository.findAll();
    }

    public Conversation getConversation(
            UUID id) {

        return repository
                .findById(id)
                .orElseThrow(() ->
                        new RuntimeException(
                                "Conversation not found"));
    }
}