package com.es2.retrieval_service.dto;

import java.util.Map;
import java.util.UUID;

public record SearchResultResponse(
        UUID documentId,
        String content,
        double score,
        Map<String, Object> metadata) {
}
