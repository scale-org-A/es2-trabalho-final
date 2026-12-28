package com.es2.agent_service.client.http;

import java.util.Map;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.es2.agent_service.client.LlmGatewayClient;
import com.es2.agent_service.error.ServiceUnavailableException;
import com.es2.agent_service.model.LlmGenerationResult;

import io.micrometer.observation.ObservationRegistry;

@Component
@ConditionalOnProperty(name = "agent.use-mocks", havingValue = "false")
public class HttpLlmGatewayClient implements LlmGatewayClient {

    private final RestClient client;

    public HttpLlmGatewayClient(
            @Value("${integration.llm-gateway-url}") String baseUrl,
            @Value("${agent.timeout-ms:5000}") int timeoutMs,
            ObservationRegistry observationRegistry) {
        this.client = HttpClientSupport.create(baseUrl, timeoutMs, observationRegistry);
    }

    @Override
    public LlmGenerationResult generate(String model, String prompt, double temperature, int maxTokens,
            String correlationId, UUID userId) {
        try {
            LlmGenerationResult result = HttpClientSupport.headers(client.post().uri("/v1/llm/generate"), correlationId, userId)
                    .body(Map.of("model", model, "prompt", prompt, "temperature", temperature, "maxTokens", maxTokens))
                    .retrieve()
                    .body(LlmGenerationResult.class);
            if (result == null) {
                throw new RestClientException("Resposta vazia do llm-gateway");
            }
            return result;
        } catch (RestClientException exception) {
            throw new ServiceUnavailableException("LLM_UNAVAILABLE",
                    "O modelo local não está disponível.", Map.of("cause", exception.getClass().getSimpleName()));
        }
    }
}
