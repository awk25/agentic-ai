package com.example.agent.rag.retrieval;

import com.example.agent.infra.persistence.repository.DocumentChunkRepository;
import com.example.agent.rag.embedding.EmbeddingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * PostgreSQL-based retrieval service using PGVector.
 */
@Service
@ConditionalOnProperty(name = "app.rag.enabled", havingValue = "true", matchIfMissing = false)
public class PostgresRetrievalService implements RetrievalService {

    private static final Logger log = LoggerFactory.getLogger(PostgresRetrievalService.class);

    private final EmbeddingService embeddingService;
    private final DocumentChunkRepository chunkRepository;

    public PostgresRetrievalService(
            EmbeddingService embeddingService,
            DocumentChunkRepository chunkRepository) {
        this.embeddingService = embeddingService;
        this.chunkRepository = chunkRepository;
    }

    @Override
    public List<RetrievedChunk> retrieve(String query, RetrievalOptions options) {
        log.info("Retrieving chunks for query: {}", query);

        try {
            float[] queryEmbedding = embeddingService.embed(query);
            String embeddingStr = vectorToPgString(queryEmbedding);

            List<com.example.agent.infra.persistence.entity.DocumentChunkEntity> results =
                chunkRepository.findSimilar(embeddingStr, options.maxChunks());

            return results.stream()
                .map(entity -> new RetrievedChunk(
                    entity.getContent(),
                    entity.getDocumentId(),
                    entity.getChunkIndex(),
                    1.0, // Distance - calculate properly if available
                    Map.of(
                        "sourceType", entity.getSourceType() != null ? entity.getSourceType() : "unknown",
                        "sourceId", entity.getSourceId() != null ? entity.getSourceId() : "",
                        "createdAt", entity.getCreatedAt() != null ? entity.getCreatedAt().toString() : ""
                    )
                ))
                .filter(c -> c.score() >= options.minScore())
                .toList();

        } catch (Exception e) {
            log.error("Retrieval failed: {}", e.getMessage(), e);
            return List.of();
        }
    }

    private String vectorToPgString(float[] vector) {
        double[] doubleVector = new double[vector.length];
        for (int i = 0; i < vector.length; i++) {
            doubleVector[i] = vector[i];
        }
        return Arrays.toString(doubleVector);
    }
}