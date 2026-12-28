package com.es2.retrieval_service.repository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Repository;

import com.es2.retrieval_service.model.Document;
import com.es2.retrieval_service.model.RetrievalResult;
import com.es2.retrieval_service.repository.RetrievalRepository;

@Repository
public class ChromaRetrievalRepository implements RetrievalRepository {
    private final VectorStore vectorStore;

    public ChromaRetrievalRepository(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    @Override
    public void save(Document document) {
        Map<String, Object> metadata = new HashMap<>(document.metadata());

        metadata.put("documentId", document.documentId().toString());
        metadata.put("title", document.title());

        var vectorDocument = org.springframework.ai.document.Document.builder()
                .id(document.documentId().toString())
                .text(document.content())
                .metadata(metadata)
                .build();

        vectorStore.add(List.of(vectorDocument));
    }

    @Override
    public List<RetrievalResult> search(String query, int topK) {
        var request = SearchRequest.builder()
                .query(query)
                .topK(topK)
                .build();
        return vectorStore.similaritySearch(request)
                .stream()
                .map(result -> new RetrievalResult(
                        UUID.fromString(
                                result.getMetadata()
                                        .get("documentId")
                                        .toString()),
                        result.getText(),
                        result.getScore() == null
                                ? 0.0
                                : result.getScore(),
                        result.getMetadata()))
                .toList();
    }
}