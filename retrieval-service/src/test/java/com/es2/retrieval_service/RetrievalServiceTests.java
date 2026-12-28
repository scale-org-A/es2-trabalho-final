package com.es2.retrieval_service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.es2.retrieval_service.dto.DocumentIndexRequest;
import com.es2.retrieval_service.dto.SearchRequest;
import com.es2.retrieval_service.model.Document;
import com.es2.retrieval_service.model.RetrievalResult;
import com.es2.retrieval_service.repository.RetrievalRepository;
import com.es2.retrieval_service.service.RetrievalService;

class RetrievalServiceTests {

    private static final UUID DOCUMENT_ID =
            UUID.fromString("72be7085-6501-4f7f-bfa0-f8a598827e7d");

    @Test
    void indexesDocumentThroughRepository() {
        RetrievalRepository repository = mock(RetrievalRepository.class);
        RetrievalService service = new RetrievalService(repository);
        DocumentIndexRequest request = new DocumentIndexRequest(
                DOCUMENT_ID,
                "Microsserviços",
                "Conteúdo indexável.",
                Map.of("source", "aula.pdf"));

        var response = service.indexDocument(request);

        ArgumentCaptor<Document> captor = ArgumentCaptor.forClass(Document.class);
        verify(repository).save(captor.capture());
        assertEquals(DOCUMENT_ID, captor.getValue().documentId());
        assertEquals("INDEXED", response.status());
    }

    @Test
    void mapsRepositorySearchResultsToApiResponse() {
        RetrievalRepository repository = mock(RetrievalRepository.class);
        when(repository.search("microsserviços", 5)).thenReturn(List.of(
                new RetrievalResult(
                        DOCUMENT_ID,
                        "Conteúdo recuperado.",
                        0.91,
                        Map.of("source", "aula.pdf"))));
        RetrievalService service = new RetrievalService(repository);

        var response = service.search(new SearchRequest("microsserviços", 5));

        assertEquals(1, response.results().size());
        assertEquals(DOCUMENT_ID, response.results().getFirst().documentId());
        assertEquals(0.91, response.results().getFirst().score());
    }
}
