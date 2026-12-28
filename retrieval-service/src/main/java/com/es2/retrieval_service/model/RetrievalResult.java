package com.es2.retrieval_service.model;

import java.util.Map;
import java.util.UUID;

public record RetrievalResult(
        UUID documentId,
        String content,
        double score,
        Map<String, Object> metadata) {
}
