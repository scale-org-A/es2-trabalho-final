package com.es2.retrieval_service.controller;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.es2.retrieval_service.dto.DocumentIndexRequest;
import com.es2.retrieval_service.dto.DocumentIndexResponse;
import com.es2.retrieval_service.dto.SearchRequest;
import com.es2.retrieval_service.dto.SearchResponse;
import com.es2.retrieval_service.service.RetrievalService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/v1/retrieval")
public class RetrievalController {

    private final RetrievalService retrievalService;

    public RetrievalController(RetrievalService retrievalService) {
        this.retrievalService = retrievalService;
    }

    @PostMapping("/documents")
    @ResponseStatus(HttpStatus.CREATED)
    public DocumentIndexResponse indexDocument(
            @RequestHeader(value = "X-Correlation-Id", required = false) UUID correlationId,
            @RequestHeader(value = "X-User-Id", required = false) UUID userId,
            @Valid @RequestBody DocumentIndexRequest request) {
        return retrievalService.indexDocument(request);
    }

    @PostMapping("/search")
    public SearchResponse search(
            @RequestHeader(value = "X-Correlation-Id", required = false) UUID correlationId,
            @RequestHeader(value = "X-User-Id", required = false) UUID userId,
            @Valid @RequestBody SearchRequest request) {
        return retrievalService.search(request);
    }
}
