package com.es2.memory_service.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.es2.memory_service.model.Message;

public interface MessageRepository
        extends JpaRepository<Message, UUID> {

    List<Message> findByConversationId(
            UUID conversationId);
}