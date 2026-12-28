package com.es2.agent_service.client.http;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.es2.agent_service.client.RetrievalServiceClient;
import com.es2.agent_service.error.ServiceUnavailableException;
import com.es2.agent_service.model.RetrievalResult;

import io.micrometer.observation.ObservationRegistry;

@Component
@ConditionalOnProperty(name = "agent.use-mocks", havingValue = "false")
public class HttpRetrievalServiceClient implements RetrievalServiceClient {
    private final RestClient client;

    public HttpRetrievalServiceClient(@Value("${integration.retrieval-service-url}") String baseUrl,
            @Value("${agent.timeout-ms:5000}") int timeoutMs,
            ObservationRegistry observationRegistry) {
        this.client = HttpClientSupport.create(baseUrl, timeoutMs, observationRegistry);
    }

    @Override
    public List<RetrievalResult> search(String query, int topK, String correlationId, UUID userId) {
        try {
            SearchResponse result = HttpClientSupport.headers(client.post().uri("/v1/retrieval/search"), correlationId, userId)
                    .body(Map.of("query", query, "topK", topK)).retrieve().body(SearchResponse.class);
            return result == null || result.results() == null ? List.of() : result.results();
        } catch (RestClientException exception) {
            throw new ServiceUnavailableException("RETRIEVAL_UNAVAILABLE", "A busca semântica não está disponível.",
                    Map.of("cause", exception.getClass().getSimpleName()));
        }
    }

    private record SearchResponse(List<RetrievalResult> results) { }
}
