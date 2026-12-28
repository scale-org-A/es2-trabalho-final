package com.es2.retrieval_service.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record SearchRequest(
        @NotBlank String query,
        @NotNull @Min(1) @Max(100) Integer topK) {
}
