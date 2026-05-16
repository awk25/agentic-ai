package com.example.agent.rag.retrieval;

import com.example.agent.rag.chunking.ChunkingStrategy;
import com.example.agent.rag.chunking.ChunkingStrategy.Chunk;
import com.example.agent.rag.embedding.EmbeddingService;
import java.util.List;

/**
 * Service for retrieving relevant document chunks.
 */
public interface RetrievalService {

    /**
     * Retrieve relevant chunks for a query.
     */
    List<RetrievedChunk> retrieve(String query, RetrievalOptions options);

    /**
     * Options for retrieval.
     */
    record RetrievalOptions(
        int maxChunks,
        double minScore,
        String sourceType
    ) {
        public static RetrievalOptions defaults() {
            return new RetrievalOptions(5, 0.5, null);
        }
    }

    /**
     * Retrieved chunk with score.
     */
    record RetrievedChunk(
        String content,
        String documentId,
        int chunkIndex,
        double score,
        java.util.Map<String, Object> metadata
    ) {}
}