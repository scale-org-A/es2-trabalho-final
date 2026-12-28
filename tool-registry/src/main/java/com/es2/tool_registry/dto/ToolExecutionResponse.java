package com.es2.tool_registry.dto;

public record ToolExecutionResponse(
        String toolName,
        String result,
        String status
) {
}