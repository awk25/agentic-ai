package com.example.agent.rag.embedding;

/**
 * Service for generating text embeddings.
 */
public interface EmbeddingService {

    /**
     * Generate embedding for a single text.
     */
    float[] embed(String text);

    /**
     * Generate embeddings for multiple texts.
     */
    float[][] embedBatch(Iterable<String> texts);

    /**
     * Get the dimension of embeddings this service produces.
     */
    int dimension();
}