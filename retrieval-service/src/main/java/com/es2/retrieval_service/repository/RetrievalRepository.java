package com.es2.retrieval_service.repository;

import java.util.List;

import com.es2.retrieval_service.model.Document;
import com.es2.retrieval_service.model.RetrievalResult;

/** Contract to be implemented by a ChromaDB or Qdrant adapter. */
public interface RetrievalRepository {

    void save(Document document);

    List<RetrievalResult> search(String query, int topK);
}
