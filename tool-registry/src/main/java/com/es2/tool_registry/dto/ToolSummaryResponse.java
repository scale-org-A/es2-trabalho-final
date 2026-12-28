package com.es2.tool_registry.dto;

import java.util.Map;

public record ToolSummaryResponse(
        String name,
        String description,
        Map<String, String> inputSchema
) {
}