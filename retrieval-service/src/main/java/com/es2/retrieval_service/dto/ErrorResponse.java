package com.es2.retrieval_service.dto;

import java.util.Map;

public record ErrorResponse(
        String timestamp,
        String service,
        String code,
        String message,
        String correlationId,
        Map<String, Object> details) {
}
