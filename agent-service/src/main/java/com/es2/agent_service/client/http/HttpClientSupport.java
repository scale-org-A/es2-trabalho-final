package com.es2.agent_service.client.http;

import java.time.Duration;
import java.util.UUID;

import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import io.micrometer.observation.ObservationRegistry;

final class HttpClientSupport {

    private HttpClientSupport() {
    }

    static RestClient create(String baseUrl, int timeoutMs, ObservationRegistry observationRegistry) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofMillis(timeoutMs));
        requestFactory.setReadTimeout(Duration.ofMillis(timeoutMs));
        return RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .observationRegistry(observationRegistry)
                .build();
    }

    static RestClient.RequestBodySpec headers(RestClient.RequestBodySpec request, String correlationId, UUID userId) {
        return request.header("X-Correlation-Id", correlationId).header("X-User-Id", userId.toString());
    }
}
