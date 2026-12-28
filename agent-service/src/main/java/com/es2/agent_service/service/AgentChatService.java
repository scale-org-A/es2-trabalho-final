package com.es2.agent_service.service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.es2.agent_service.client.LlmGatewayClient;
import com.es2.agent_service.client.MemoryServiceClient;
import com.es2.agent_service.client.RetrievalServiceClient;
import com.es2.agent_service.client.ToolRegistryClient;
import com.es2.agent_service.config.AgentProperties;
import com.es2.agent_service.dto.AgentChatResponse;
import com.es2.agent_service.dto.AgentStep;
import com.es2.agent_service.dto.ChatRequest;
import com.es2.agent_service.error.ServiceUnavailableException;
import com.es2.agent_service.messaging.AgentEventPublisher;
import com.es2.agent_service.model.AgentEvent;
import com.es2.agent_service.model.ConversationHistory;
import com.es2.agent_service.model.LlmGenerationResult;
import com.es2.agent_service.model.RetrievalResult;
import com.es2.agent_service.model.ToolExecutionResult;

@Service
public class AgentChatService {

    private final MemoryServiceClient memoryServiceClient;
    private final RetrievalServiceClient retrievalServiceClient;
    private final ToolRegistryClient toolRegistryClient;
    private final LlmGatewayClient llmGatewayClient;
    private final AgentEventPublisher agentEventPublisher;
    private final CalculatorExpressionExtractor calculatorExpressionExtractor;
    private final AgentProperties agentProperties;
    private final String serviceName;

    public AgentChatService(
            MemoryServiceClient memoryServiceClient,
            RetrievalServiceClient retrievalServiceClient,
            ToolRegistryClient toolRegistryClient,
            LlmGatewayClient llmGatewayClient,
            AgentEventPublisher agentEventPublisher,
            CalculatorExpressionExtractor calculatorExpressionExtractor,
            AgentProperties agentProperties,
            @Value("${spring.application.name:agent-service}") String serviceName) {
        this.memoryServiceClient = memoryServiceClient;
        this.retrievalServiceClient = retrievalServiceClient;
        this.toolRegistryClient = toolRegistryClient;
        this.llmGatewayClient = llmGatewayClient;
        this.agentEventPublisher = agentEventPublisher;
        this.calculatorExpressionExtractor = calculatorExpressionExtractor;
        this.agentProperties = agentProperties;
        this.serviceName = serviceName;
    }

    public AgentChatResponse chat(ChatRequest request, String incomingCorrelationId) {
        String correlationId = normalizeCorrelationId(incomingCorrelationId);
        List<AgentStep> steps = new ArrayList<>();

        publishEvent("agent.request.received", "REQUEST_RECEIVED", correlationId, request, Map.of(
                "useMemory", useMemory(request),
                "useRetrieval", useRetrieval(request)));

        ConversationHistory conversationHistory = null;
        if (useMemory(request)) {
            conversationHistory = memoryServiceClient.getConversation(request.conversationId(), request.userId(), correlationId);
            steps.add(successStep("MEMORY_READ", "memory-service", null));
        }

        List<RetrievalResult> retrievalResults = List.of();
        if (useRetrieval(request)) {
            retrievalResults = retrievalServiceClient.search(request.message(), 5, correlationId, request.userId());
            steps.add(successStep("RETRIEVAL_SEARCH", "retrieval-service", null));
        }

        ToolExecutionResult toolExecutionResult = null;
        Optional<String> expression = calculatorExpressionExtractor.extract(request.message());
        if (expression.isPresent()) {
            toolRegistryClient.listTools(correlationId, request.userId());
            toolExecutionResult = toolRegistryClient.executeTool(
                    "calculator",
                    Map.of("expression", expression.get()), correlationId, request.userId());
            steps.add(successStep("TOOL_CALL", "tool-registry", "calculator"));

            publishEvent("agent.tool.called", "TOOL_CALLED", correlationId, request, Map.of(
                    "toolName", "calculator",
                    "status", toolExecutionResult.status()));
        }

        String prompt = buildPrompt(request, conversationHistory, retrievalResults, expression.orElse(null), toolExecutionResult);

        try {
            LlmGenerationResult llmGenerationResult = llmGatewayClient.generate(
                    agentProperties.getDefaultModel(),
                    prompt,
                    0.2,
                    800,
                    correlationId,
                    request.userId());

            steps.add(successStep("LLM_CALL", "llm-gateway", null));

            publishEvent("agent.llm.called", "LLM_CALLED", correlationId, request, Map.of(
                    "model", llmGenerationResult.model(),
                    "durationMs", llmGenerationResult.durationMs(),
                    "status", "SUCCESS"));

            if (useMemory(request) && agentProperties.isUseMocks()) {
                memoryServiceClient.appendMessage(request.conversationId(), request.userId(), "USER", request.message(), correlationId);
                memoryServiceClient.appendMessage(request.conversationId(), request.userId(), "ASSISTANT", llmGenerationResult.content(), correlationId);
            }

            publishEvent("agent.response.generated", "RESPONSE_GENERATED", correlationId, request, Map.of(
                    "useMemory", useMemory(request),
                    "userMessage", request.message(),
                    "assistantMessage", llmGenerationResult.content(),
                    "degraded", false,
                    "status", "SUCCESS"));

            return new AgentChatResponse(
                    request.conversationId(),
                    llmGenerationResult.content(),
                    false,
                    null,
                    List.copyOf(steps));
        } catch (ServiceUnavailableException exception) {
            if (!"LLM_UNAVAILABLE".equals(exception.getCode())) {
                throw exception;
            }
            steps.add(new AgentStep("LLM_CALL", "llm-gateway", "FAILED", null));
            steps.add(new AgentStep("FALLBACK", serviceName, "SUCCESS", null));

            publishEvent("agent.llm.called", "LLM_CALLED", correlationId, request, Map.of(
                    "model", agentProperties.getDefaultModel(),
                    "status", "FAILED"));

            publishEvent("agent.error", "AGENT_ERROR", correlationId, request, Map.of(
                    "code", exception.getCode(),
                    "status", "FAILED"));

            if (useMemory(request) && agentProperties.isUseMocks()) {
                memoryServiceClient.appendMessage(request.conversationId(), request.userId(), "USER", request.message(), correlationId);
                memoryServiceClient.appendMessage(
                        request.conversationId(),
                        request.userId(),
                        "ASSISTANT",
                        agentProperties.getFallbackMessage(),
                        correlationId);
            }

            publishEvent("agent.response.generated", "RESPONSE_GENERATED", correlationId, request, Map.of(
                    "useMemory", useMemory(request),
                    "userMessage", request.message(),
                    "assistantMessage", agentProperties.getFallbackMessage(),
                    "degraded", true,
                    "status", "SUCCESS"));

            return new AgentChatResponse(
                    request.conversationId(),
                    agentProperties.getFallbackMessage(),
                    true,
                    exception.getCode(),
                    List.copyOf(steps));
        }
    }

    private boolean useMemory(ChatRequest request) {
        return request.useMemory() == null || request.useMemory();
    }

    private boolean useRetrieval(ChatRequest request) {
        return request.useRetrieval() == null || request.useRetrieval();
    }

    private AgentStep successStep(String type, String service, String toolName) {
        return new AgentStep(type, service, "SUCCESS", toolName);
    }

    private String buildPrompt(
            ChatRequest request,
            ConversationHistory conversationHistory,
            List<RetrievalResult> retrievalResults,
            String expression,
            ToolExecutionResult toolExecutionResult) {

        StringBuilder builder = new StringBuilder();
        builder.append("USER_MESSAGE: ").append(request.message()).append('\n');

        if (conversationHistory != null && !conversationHistory.messages().isEmpty()) {
            builder.append("MEMORY_CONTEXT: ")
                    .append(conversationHistory.messages().size())
                    .append(" mensagens anteriores disponíveis.")
                    .append('\n');
        }

        if (!retrievalResults.isEmpty()) {
            builder.append("RETRIEVAL_CONTEXT: ")
                    .append(retrievalResults.getFirst().content())
                    .append('\n');
        }

        if (expression != null && toolExecutionResult != null) {
            builder.append("TOOL_RESULT: ")
                    .append(expression)
                    .append(" = ")
                    .append(toolExecutionResult.result())
                    .append('\n');
        }

        return builder.toString();
    }

    private String normalizeCorrelationId(String incomingCorrelationId) {
        if (incomingCorrelationId == null || incomingCorrelationId.isBlank()) {
            return UUID.randomUUID().toString();
        }
        return incomingCorrelationId;
    }

    private void publishEvent(
            String routingKey,
            String type,
            String correlationId,
            ChatRequest request,
            Map<String, Object> metadata) {

        agentEventPublisher.publish(routingKey, new AgentEvent(
                UUID.randomUUID(),
                correlationId,
                request.conversationId(),
                request.userId(),
                serviceName,
                type,
                Instant.now(),
                metadata));
    }
}
