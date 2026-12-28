package com.es2.agent_service.client.http;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.es2.agent_service.client.MemoryServiceClient;
import com.es2.agent_service.error.ServiceUnavailableException;
import com.es2.agent_service.model.ConversationHistory;

import io.micrometer.observation.ObservationRegistry;

@Component
@ConditionalOnProperty(name = "agent.use-mocks", havingValue = "false")
public class HttpMemoryServiceClient implements MemoryServiceClient {

    private final RestClient client;

    public HttpMemoryServiceClient(@Value("${integration.memory-service-url}") String baseUrl,
            @Value("${agent.timeout-ms:5000}") int timeoutMs,
            ObservationRegistry observationRegistry) {
        this.client = HttpClientSupport.create(baseUrl, timeoutMs, observationRegistry);
    }

    @Override
    public ConversationHistory getConversation(UUID conversationId, UUID userId, String correlationId) {
        try {
            ConversationHistory result = client.get().uri("/v1/memory/conversations/{id}", conversationId)
                    .header("X-Correlation-Id", correlationId).header("X-User-Id", userId.toString())
                    .retrieve().body(ConversationHistory.class);
            return result == null ? new ConversationHistory(conversationId, java.util.List.of()) : result;
        } catch (RestClientException exception) {
            throw unavailable(exception);
        }
    }

    @Override
    public void appendMessage(UUID conversationId, UUID userId, String role, String content, String correlationId) {
        try {
            HttpClientSupport.headers(client.post().uri("/v1/memory/messages"), correlationId, userId)
                    .body(Map.of("conversationId", conversationId, "userId", userId, "role", role,
                            "content", content, "timestamp", Instant.now()))
                    .retrieve().toBodilessEntity();
        } catch (RestClientException exception) {
            throw unavailable(exception);
        }
    }

    private ServiceUnavailableException unavailable(RestClientException exception) {
        return new ServiceUnavailableException("MEMORY_UNAVAILABLE", "O serviço de memória não está disponível.",
                Map.of("cause", exception.getClass().getSimpleName()));
    }
}
