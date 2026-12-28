package com.es2.agent_service.model;

public record LlmGenerationResult(
        String model,
        String content,
        int tokensUsed,
        long durationMs) {
}
