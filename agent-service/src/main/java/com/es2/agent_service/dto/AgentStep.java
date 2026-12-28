package com.es2.agent_service.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record AgentStep(
        String type,
        String service,
        String status,
        String toolName) {
}
