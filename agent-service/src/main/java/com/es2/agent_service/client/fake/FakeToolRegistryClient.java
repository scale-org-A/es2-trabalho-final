package com.es2.agent_service.client.fake;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import com.es2.agent_service.client.ToolRegistryClient;
import com.es2.agent_service.error.ServiceException;
import com.es2.agent_service.model.ToolDefinition;
import com.es2.agent_service.model.ToolExecutionResult;

@Component
@ConditionalOnProperty(name = "agent.use-mocks", havingValue = "true", matchIfMissing = true)
public class FakeToolRegistryClient implements ToolRegistryClient {

    @Override
    public List<ToolDefinition> listTools(String correlationId, java.util.UUID userId) {
        return List.of(new ToolDefinition(
                "calculator",
                "Executa cálculos matemáticos simples.",
                Map.of("expression", "string")));
    }

    @Override
    public ToolExecutionResult executeTool(String toolName, Map<String, Object> input,
            String correlationId, java.util.UUID userId) {
        if (!"calculator".equals(toolName)) {
            throw new ServiceException("TOOL_UNAVAILABLE", "Ferramenta não encontrada.");
        }

        Object expressionValue = input.get("expression");
        if (!(expressionValue instanceof String expression)) {
            throw new ServiceException("VALIDATION_ERROR", "O campo expression deve ser uma string.");
        }

        String result = evaluate(expression);
        return new ToolExecutionResult(toolName, result, "SUCCESS");
    }

    private String evaluate(String expression) {
        String normalized = expression.trim().replaceAll("\\s+", " ");
        String[] parts = normalized.split(" ");
        if (parts.length != 3) {
            throw new ServiceException("VALIDATION_ERROR", "A calculadora mock suporta apenas operações binarias simples.");
        }

        BigDecimal left = new BigDecimal(parts[0]);
        BigDecimal right = new BigDecimal(parts[2]);
        return switch (parts[1]) {
            case "+" -> strip(left.add(right));
            case "-" -> strip(left.subtract(right));
            case "*" -> strip(left.multiply(right));
            case "/" -> {
                if (right.compareTo(BigDecimal.ZERO) == 0) {
                    throw new ServiceException("VALIDATION_ERROR", "Divisão por zero não é permitida.");
                }
                yield strip(left.divide(right, 4, RoundingMode.HALF_UP));
            }
            default -> throw new ServiceException("VALIDATION_ERROR", "Operador não suportado pela calculadora mock.");
        };
    }

    private String strip(BigDecimal value) {
        return value.stripTrailingZeros().toPlainString();
    }
}
