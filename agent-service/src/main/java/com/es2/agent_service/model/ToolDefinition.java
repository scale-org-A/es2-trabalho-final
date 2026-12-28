package com.es2.agent_service.model;

import java.util.Map;

public record ToolDefinition(
        String name,
        String description,
        Map<String, String> inputSchema) {
}
