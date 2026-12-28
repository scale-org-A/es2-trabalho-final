package com.es2.tool_registry.dto;

import java.util.List;

public record ToolsResponse(
        List<ToolSummaryResponse> tools
) {
}