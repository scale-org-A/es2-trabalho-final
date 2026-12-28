package com.es2.agent_service.client.fake;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Component;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import com.es2.agent_service.client.RetrievalServiceClient;
import com.es2.agent_service.model.RetrievalResult;

@Component
@ConditionalOnProperty(name = "agent.use-mocks", havingValue = "true", matchIfMissing = true)
public class FakeRetrievalServiceClient implements RetrievalServiceClient {

    @Override
    public List<RetrievalResult> search(String query, int topK, String correlationId, UUID userId) {
        String content = query.toLowerCase().contains("microsserv")
                ? "Microsserviços são uma abordagem arquitetural com serviços pequenos e independentes."
                : "Contexto recuperado via mock para apoiar a resposta do agente.";

        RetrievalResult result = new RetrievalResult(
                UUID.nameUUIDFromBytes(query.getBytes(StandardCharsets.UTF_8)),
                content,
                0.91,
                Map.of(
                        "source", "mock-knowledge-base.md",
                        "topK", topK));

        return List.of(result);
    }
}
