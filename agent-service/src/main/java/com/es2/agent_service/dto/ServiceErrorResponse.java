package com.es2.agent_service.dto;

import java.util.Map;

public record ServiceErrorResponse(
        String timestamp,
        String service,
        String code,
        String message,
        String correlationId,
        Map<String, Object> details) {
}
