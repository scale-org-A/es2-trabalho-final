package com.es2.retrieval_service.dto;

import java.util.UUID;

public record DocumentIndexResponse(UUID documentId, String status) {
}
