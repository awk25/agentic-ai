package com.example.agent.rag.embedding;

import org.springframework.stereotype.Component;
import java.util.stream.StreamSupport;

/**
 * Placeholder embedding service.
 * TODO: Integrate with OpenAI Embeddings API or Ollama.
 */
@Component
public class PlaceholderEmbeddingService implements EmbeddingService {

    private static final int DEFAULT_DIMENSION = 1536;

    @Override
    public float[] embed(String text) {
        // Placeholder: generate deterministic "embeddings" based on text hash
        // In production, this would call OpenAI Embeddings API or Ollama
        float[] embedding = new float[DEFAULT_DIMENSION];
        if (text != null && !text.isEmpty()) {
            int hash = text.hashCode();
            for (int i = 0; i < DEFAULT_DIMENSION; i++) {
                embedding[i] = (float) Math.sin((hash + i) * 0.1f) * 0.1f;
            }
        }
        return embedding;
    }

    @Override
    public float[][] embedBatch(Iterable<String> texts) {
        return StreamSupport.stream(texts.spliterator(), false)
            .map(this::embed)
            .toArray(float[][]::new);
    }

    @Override
    public int dimension() {
        return DEFAULT_DIMENSION;
    }
}