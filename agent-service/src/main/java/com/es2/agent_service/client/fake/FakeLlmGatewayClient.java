package com.es2.agent_service.client.fake;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import com.es2.agent_service.client.LlmGatewayClient;
import com.es2.agent_service.config.AgentProperties;
import com.es2.agent_service.error.ServiceUnavailableException;
import com.es2.agent_service.model.LlmGenerationResult;

@Component
@ConditionalOnProperty(name = "agent.use-mocks", havingValue = "true", matchIfMissing = true)
public class FakeLlmGatewayClient implements LlmGatewayClient {

    private static final Pattern TOOL_RESULT_PATTERN = Pattern.compile("TOOL_RESULT: (.+)");

    private final AgentProperties agentProperties;

    public FakeLlmGatewayClient(AgentProperties agentProperties) {
        this.agentProperties = agentProperties;
    }

    @Override
    public LlmGenerationResult generate(String model, String prompt, double temperature, int maxTokens,
            String correlationId, java.util.UUID userId) {
        if (!agentProperties.isLlmAvailable()) {
            throw new ServiceUnavailableException(
                    "LLM_UNAVAILABLE",
                    "O modelo local não está disponível.");
        }

        String content = "Resposta simulada pelo llm-gateway.";
        Matcher matcher = TOOL_RESULT_PATTERN.matcher(prompt);
        if (matcher.find()) {
            content = matcher.group(1).trim();
            if (!content.endsWith(".")) {
                content = content + ".";
            }
        } else if (prompt.contains("RETRIEVAL_CONTEXT:")) {
            content = "Resposta simulada com apoio do contexto recuperado.";
        }

        return new LlmGenerationResult(model, content, Math.min(maxTokens, 128), 75L);
    }
}
