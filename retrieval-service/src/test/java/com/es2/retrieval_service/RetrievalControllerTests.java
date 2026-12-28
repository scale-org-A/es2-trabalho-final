package com.es2.retrieval_service;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.es2.retrieval_service.controller.HealthController;
import com.es2.retrieval_service.controller.RetrievalController;
import com.es2.retrieval_service.dto.DocumentIndexResponse;
import com.es2.retrieval_service.dto.SearchResponse;
import com.es2.retrieval_service.dto.SearchResultResponse;
import com.es2.retrieval_service.service.RetrievalService;

@WebMvcTest({RetrievalController.class, HealthController.class})
class RetrievalControllerTests {

    private static final UUID DOCUMENT_ID =
            UUID.fromString("72be7085-6501-4f7f-bfa0-f8a598827e7d");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RetrievalService retrievalService;

    @Value("${spring.application.name}")
    private String applicationName;

    @Test
    void usesExpectedEurekaApplicationName() {
        assertEquals("retrieval-service", applicationName);
    }

    @Test
    void healthIsUp() throws Exception {
        mockMvc.perform(get("/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.service").value("retrieval-service"))
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void validatesSearchRequest() throws Exception {
        mockMvc.perform(post("/v1/retrieval/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"query\":\"\",\"topK\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void returnsSemanticSearchResults() throws Exception {
        when(retrievalService.search(any())).thenReturn(new SearchResponse(List.of(
                new SearchResultResponse(
                        DOCUMENT_ID,
                        "Microsserviços são serviços independentes.",
                        0.91,
                        Map.of("source", "aula.pdf", "page", 2)))));

        mockMvc.perform(post("/v1/retrieval/search")
                        .header("X-Correlation-Id", "9d8f6e3e-8c3a-4e0a-b73e-0f50fd2f63aa")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"query\":\"O que são microsserviços?\",\"topK\":5}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results[0].documentId").value(DOCUMENT_ID.toString()))
                .andExpect(jsonPath("$.results[0].content")
                        .value("Microsserviços são serviços independentes."))
                .andExpect(jsonPath("$.results[0].score").value(0.91))
                .andExpect(jsonPath("$.results[0].metadata.source").value("aula.pdf"));
    }

    @Test
    void indexesDocument() throws Exception {
        when(retrievalService.indexDocument(any()))
                .thenReturn(new DocumentIndexResponse(DOCUMENT_ID, "INDEXED"));

        mockMvc.perform(post("/v1/retrieval/documents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "documentId": "72be7085-6501-4f7f-bfa0-f8a598827e7d",
                                  "title": "Microsserviços",
                                  "content": "Texto para indexação.",
                                  "metadata": {"source": "aula.pdf"}
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.documentId").value(DOCUMENT_ID.toString()))
                .andExpect(jsonPath("$.status").value("INDEXED"));
    }
}
