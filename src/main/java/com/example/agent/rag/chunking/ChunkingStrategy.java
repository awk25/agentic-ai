package com.example.agent.rag.chunking;

import java.util.List;

/**
 * Strategy for chunking documents into smaller pieces.
 */
public interface ChunkingStrategy {

    /**
     * Chunk text into smaller pieces.
     */
    List<Chunk> chunk(String text);

    /**
     * Chunk text with metadata.
     */
    List<Chunk> chunk(String text, java.util.Map<String, Object> metadata);

    public record Chunk(
        String content,
        int index,
        java.util.Map<String, Object> metadata
    ) {}
}