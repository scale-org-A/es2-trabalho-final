package com.es2.agent_service.model;

public record ToolExecutionResult(
        String toolName,
        String result,
        String status) {
}
