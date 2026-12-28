package com.es2.retrieval_service.dto;

import java.util.Map;
import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record DocumentIndexRequest(
        @NotNull UUID documentId,
        @NotBlank String title,
        @NotBlank String content,
        @NotNull Map<String, Object> metadata) {
}
