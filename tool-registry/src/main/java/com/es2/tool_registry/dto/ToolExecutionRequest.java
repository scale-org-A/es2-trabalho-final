package com.es2.tool_registry.dto;

import java.util.Map;

public record ToolExecutionRequest(
        Map<String, Object> input
) {
}