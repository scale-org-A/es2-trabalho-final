package com.es2.retrieval_service.dto;

import java.util.List;

public record SearchResponse(List<SearchResultResponse> results) {
}
