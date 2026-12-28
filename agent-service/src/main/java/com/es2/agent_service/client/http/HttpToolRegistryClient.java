package com.es2.agent_service.client.http;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.es2.agent_service.client.ToolRegistryClient;
import com.es2.agent_service.error.ServiceUnavailableException;
import com.es2.agent_service.model.ToolDefinition;
import com.es2.agent_service.model.ToolExecutionResult;

import io.micrometer.observation.ObservationRegistry;

@Component
@ConditionalOnProperty(name = "agent.use-mocks", havingValue = "false")
public class HttpToolRegistryClient implements ToolRegistryClient {
    private final RestClient client;

    public HttpToolRegistryClient(@Value("${integration.tool-registry-url}") String baseUrl,
            @Value("${agent.timeout-ms:5000}") int timeoutMs,
            ObservationRegistry observationRegistry) {
        this.client = HttpClientSupport.create(baseUrl, timeoutMs, observationRegistry);
    }

    @Override
    public List<ToolDefinition> listTools(String correlationId, UUID userId) {
        try {
            ToolsResponse result = client.get().uri("/v1/tools").header("X-Correlation-Id", correlationId)
                    .header("X-User-Id", userId.toString()).retrieve().body(ToolsResponse.class);
            return result == null || result.tools() == null ? List.of() : result.tools();
        } catch (RestClientException exception) {
            throw unavailable(exception);
        }
    }

    @Override
    public ToolExecutionResult executeTool(String toolName, Map<String, Object> input,
            String correlationId, UUID userId) {
        try {
            ToolExecutionResult result = HttpClientSupport.headers(
                    client.post().uri("/v1/tools/{name}/execute", toolName), correlationId, userId)
                    .body(Map.of("input", input)).retrieve().body(ToolExecutionResult.class);
            if (result == null) throw new RestClientException("Resposta vazia do tool-registry");
            return result;
        } catch (RestClientException exception) {
            throw unavailable(exception);
        }
    }

    private ServiceUnavailableException unavailable(RestClientException exception) {
        return new ServiceUnavailableException("TOOL_UNAVAILABLE", "O serviço de ferramentas não está disponível.",
                Map.of("cause", exception.getClass().getSimpleName()));
    }

    private record ToolsResponse(List<ToolDefinition> tools) { }
}
