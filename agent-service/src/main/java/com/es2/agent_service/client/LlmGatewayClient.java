package com.es2.agent_service.client;

import com.es2.agent_service.model.LlmGenerationResult;

public interface LlmGatewayClient {

    LlmGenerationResult generate(String model, String prompt, double temperature, int maxTokens,
            String correlationId, java.util.UUID userId);
}
