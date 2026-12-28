package com.es2.retrieval_service.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.es2.retrieval_service.dto.HealthResponse;

@RestController
public class HealthController {

    @GetMapping("/health")
    public HealthResponse health() {
        return new HealthResponse("retrieval-service", "UP");
    }
}
