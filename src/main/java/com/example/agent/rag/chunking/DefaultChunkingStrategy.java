package com.example.agent.rag.chunking;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Default chunking strategy - splits text by tokens with overlap.
 */
public class DefaultChunkingStrategy implements ChunkingStrategy {

    private final int chunkSize;
    private final int overlap;

    public DefaultChunkingStrategy() {
        this(1000, 100);
    }

    public DefaultChunkingStrategy(int chunkSize, int overlap) {
        this.chunkSize = chunkSize;
        this.overlap = overlap;
    }

    @Override
    public List<Chunk> chunk(String text) {
        return chunk(text, Map.of());
    }

    @Override
    public List<Chunk> chunk(String text, Map<String, Object> metadata) {
        if (text == null || text.isBlank()) {
            return List.of();
        }

        List<Chunk> chunks = new ArrayList<>();
        String[] sentences = text.split("(?<=[.!?])\\s+");

        StringBuilder currentChunk = new StringBuilder();
        int currentSize = 0;
        int index = 0;

        for (String sentence : sentences) {
            int sentenceSize = sentence.split("\\s+").length;

            if (currentSize + sentenceSize > chunkSize && currentSize > 0) {
                chunks.add(new Chunk(currentChunk.toString().trim(), index, Map.copyOf(metadata)));
                index++;

                // Keep overlap
                String[] words = currentChunk.toString().split("\\s+");
                int overlapWords = Math.min(overlap, words.length);
                if (overlapWords > 0) {
                    currentChunk = new StringBuilder();
                    for (int i = words.length - overlapWords; i < words.length; i++) {
                        currentChunk.append(words[i]).append(" ");
                    }
                    currentChunk.append(sentence).append(" ");
                    currentSize = overlapWords + sentenceSize;
                } else {
                    currentChunk = new StringBuilder(sentence + " ");
                    currentSize = sentenceSize;
                }
            } else {
                currentChunk.append(sentence).append(" ");
                currentSize += sentenceSize;
            }
        }

        if (currentChunk.length() > 0) {
            chunks.add(new Chunk(currentChunk.toString().trim(), index, Map.copyOf(metadata)));
        }

        return chunks;
    }
}