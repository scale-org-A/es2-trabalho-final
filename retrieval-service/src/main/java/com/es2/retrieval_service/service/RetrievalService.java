package com.es2.retrieval_service.service;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.es2.retrieval_service.dto.DocumentIndexRequest;
import com.es2.retrieval_service.dto.DocumentIndexResponse;
import com.es2.retrieval_service.dto.SearchRequest;
import com.es2.retrieval_service.dto.SearchResponse;
import com.es2.retrieval_service.dto.SearchResultResponse;
import com.es2.retrieval_service.model.Document;
import com.es2.retrieval_service.model.RetrievalResult;
import com.es2.retrieval_service.repository.RetrievalRepository;

@Service
public class RetrievalService {

    private static final Logger LOGGER = LoggerFactory.getLogger(RetrievalService.class);

    private final RetrievalRepository repository;

    public RetrievalService(RetrievalRepository repository) {
        this.repository = repository;
    }

    public DocumentIndexResponse indexDocument(DocumentIndexRequest request) {
        LOGGER.info("Indexing document {}", request.documentId());
        repository.save(new Document(
                request.documentId(),
                request.title(),
                request.content(),
                request.metadata()));
        LOGGER.info("Document {} indexed", request.documentId());
        return new DocumentIndexResponse(request.documentId(), "INDEXED");
    }

    public SearchResponse search(SearchRequest request) {
        LOGGER.info("Running semantic search with topK={}", request.topK());
        List<RetrievalResult> results = repository.search(request.query(), request.topK());

        List<SearchResultResponse> responseResults = results.stream()
                .map(result -> new SearchResultResponse(
                        result.documentId(),
                        result.content(),
                        result.score(),
                        result.metadata()))
                .toList();

        LOGGER.info("Semantic search returned {} result(s)", responseResults.size());
        return new SearchResponse(responseResults);
    }
}
