package com.es2.memory_service.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.es2.memory_service.model.Conversation;
import com.es2.memory_service.model.Message;
import com.es2.memory_service.repository.ConversationRepository;
import com.es2.memory_service.repository.MessageRepository;

@Service
public class MessageService {

    private final MessageRepository messageRepository;
    private final ConversationRepository conversationRepository;
    private final RedisMemoryService redisMemoryService;

    public MessageService(
            MessageRepository messageRepository,
            ConversationRepository conversationRepository,
            RedisMemoryService redisMemoryService) {

        this.messageRepository = messageRepository;
        this.conversationRepository = conversationRepository;
        this.redisMemoryService = redisMemoryService;
    }

    public Message addMessage(
            UUID conversationId,
            String role,
            String content) {

        Conversation conversation =
                conversationRepository
                        .findById(conversationId)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Conversation not found"));

        Message message =
                Message.builder()
                        .conversation(conversation)
                        .role(role)
                        .content(content)
                        .timestamp(LocalDateTime.now())
                        .build();

        Message saved =
                messageRepository.save(message);

        redisMemoryService.saveMessage(
                conversationId,
                role + ": " + content);

        return saved;
    }

    public List<Message> getMessages(
            UUID conversationId) {

        return messageRepository
                .findByConversationId(conversationId);
    }
}