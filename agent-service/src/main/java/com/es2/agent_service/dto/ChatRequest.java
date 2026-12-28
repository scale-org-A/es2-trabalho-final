package com.es2.agent_service.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record ChatRequest(
        @NotNull UUID conversationId,
        @NotNull UUID userId,
        @NotBlank String message,
        Boolean useMemory,
        Boolean useRetrieval) {

    public ChatRequest withUserId(UUID newUserId) {
        return new ChatRequest(conversationId, newUserId, message, useMemory, useRetrieval);
    }
}
