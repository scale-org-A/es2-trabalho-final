package com.es2.agent_service.client;

import java.util.List;

import com.es2.agent_service.model.RetrievalResult;

public interface RetrievalServiceClient {

    List<RetrievalResult> search(String query, int topK, String correlationId, java.util.UUID userId);
}
