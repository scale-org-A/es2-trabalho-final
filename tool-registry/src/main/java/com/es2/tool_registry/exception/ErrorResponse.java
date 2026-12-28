package com.es2.tool_registry.exception;

import java.time.Instant;
import java.util.Map;

public record ErrorResponse(
        Instant timestamp,
        String service,
        String code,
        String message,
        String correlationId,
        Map<String, Object> details
) {
}