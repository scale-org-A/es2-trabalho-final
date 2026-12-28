package com.es2.retrieval_service.model;

import java.util.Map;
import java.util.UUID;

public record Document(
        UUID documentId,
        String title,
        String content,
        Map<String, Object> metadata) {
}
