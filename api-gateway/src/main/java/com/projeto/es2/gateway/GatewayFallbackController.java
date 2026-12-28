package com.projeto.es2.gateway;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/fallback")
public class GatewayFallbackController {

    @RequestMapping("/tools")
    public ResponseEntity<Map<String, Object>> tools(@RequestHeader(value = "X-Correlation-Id", required = false) String id) {
        return fallback("TOOL_UNAVAILABLE", "Ferramentas indisponíveis.", id);
    }

    @RequestMapping("/agents")
    public ResponseEntity<Map<String, Object>> agents(@RequestHeader(value = "X-Correlation-Id", required = false) String id) {
        return fallback("SERVICE_UNAVAILABLE", "O serviço de agentes está indisponível.", id);
    }

    @RequestMapping("/memory")
    public ResponseEntity<Map<String, Object>> memory(@RequestHeader(value = "X-Correlation-Id", required = false) String id) {
        return fallback("MEMORY_UNAVAILABLE", "Memória indisponível. Continuando sem histórico.", id);
    }

    @RequestMapping("/retrieval")
    public ResponseEntity<Map<String, Object>> retrieval(@RequestHeader(value = "X-Correlation-Id", required = false) String id) {
        return fallback("RETRIEVAL_UNAVAILABLE", "Busca semântica indisponível. Continuando sem RAG.", id);
    }

    @RequestMapping("/llm")
    public ResponseEntity<Map<String, Object>> llm(@RequestHeader(value = "X-Correlation-Id", required = false) String id) {
        return fallback("LLM_UNAVAILABLE", "O modelo de linguagem está indisponível.", id);
    }

    private ResponseEntity<Map<String, Object>> fallback(String code, String message, String correlationId) {
        String normalizedId = correlationId == null || correlationId.isBlank()
                ? UUID.randomUUID().toString() : correlationId;
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of(
                "timestamp", Instant.now().toString(),
                "service", "api-gateway",
                "code", code,
                "message", message,
                "correlationId", normalizedId,
                "details", Map.of()));
    }
}
