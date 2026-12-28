package com.es2.agent_service.client;

import java.util.List;
import java.util.Map;

import com.es2.agent_service.model.ToolDefinition;
import com.es2.agent_service.model.ToolExecutionResult;

public interface ToolRegistryClient {

    List<ToolDefinition> listTools(String correlationId, java.util.UUID userId);

    ToolExecutionResult executeTool(String toolName, Map<String, Object> input,
            String correlationId, java.util.UUID userId);
}
