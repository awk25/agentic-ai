package aw.base.agent.api.controller;

import aw.base.agent.rag.chunking.ChunkingStrategy;
import aw.base.agent.rag.chunking.CodeChunkingStrategy;
import aw.base.agent.rag.embedding.EmbeddingService;
import aw.base.agent.llm.client.MinimaxClient;
import aw.base.agent.api.dto.ChatRequest;
import aw.base.agent.api.dto.ChatResponse;
import aw.base.agent.infra.persistence.entity.DocumentChunkEntity;
import aw.base.agent.infra.persistence.repository.DocumentChunkRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import java.util.regex.Pattern;

import static java.util.Collections.emptyList;

/**
 * RAG controller for codebase indexing and Q&A.
 */
@RestController
@RequestMapping("/api/v1/rag")
public class RagController {

    private static final Logger log = LoggerFactory.getLogger(RagController.class);

    private final EmbeddingService embeddingService;
    private final ChunkingStrategy chunkingStrategy;
    private final MinimaxClient minimaxClient;
    private final DocumentChunkRepository chunkRepository;

    // In-memory fallback when no repo available
    private final List<StoredChunk> fallbackChunks = new ArrayList<>();

    public RagController(
            EmbeddingService embeddingService,
            MinimaxClient minimaxClient,
            DocumentChunkRepository chunkRepository) {
        this.embeddingService = embeddingService;
        this.minimaxClient = minimaxClient;
        this.chunkRepository = chunkRepository;
        this.chunkingStrategy = new CodeChunkingStrategy();
    }

    /**
     * Index all .java files from a directory.
     */
    @PostMapping("/index")
    public ResponseEntity<IndexResponse> index(
            @RequestParam("path") String path,
            @RequestParam(value = "extensions", defaultValue = ".java,.kt,.py") String extensions) {

        log.info("Indexing codebase at: {}", path);

        try {
            Path basePath = Paths.get(path);
            if (!Files.exists(basePath)) {
                return ResponseEntity.badRequest()
                    .body(new IndexResponse(0, "Path not found: " + path));
            }

            String[] exts = extensions.split(",");
            int[] count = {0};

            Files.walk(basePath)
                .filter(Files::isRegularFile)
                .filter(p -> Arrays.stream(exts).anyMatch(e -> p.toString().endsWith(e)))
                .forEach(filePath -> {
                    try {
                        String content = Files.readString(filePath);
                        String relativePath = basePath.relativize(filePath).toString();

                        var chunks = chunkingStrategy.chunk(content, Map.of(
                            "source_file", relativePath,
                            "language", detectLanguage(relativePath)
                        ));

                        for (var chunk : chunks) {
                            float[] embedding = embeddingService.embed(chunk.content());
                            String embeddingStr = floatArrayToPgVector(embedding);

                            // Save to PGVector
                            DocumentChunkEntity entity = new DocumentChunkEntity();
                            entity.setId(relativePath + "_" + chunk.index());
                            entity.setDocumentId(relativePath);
                            entity.setContent(chunk.content());
                            entity.setChunkIndex(chunk.index());
                            entity.setEmbedding(embeddingStr);
                            entity.setSourceType("code");
                            entity.setCreatedAt(java.time.Instant.now());
                            chunkRepository.save(entity);

                            count[0]++;
                        }
                    } catch (IOException e) {
                        log.warn("Failed to index {}: {}", filePath, e.getMessage());
                    }
                });

            log.info("Indexed {} chunks from {}", count[0], path);
            return ResponseEntity.ok(new IndexResponse(count[0], "Success"));

        } catch (Exception e) {
            log.error("Index failed: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError()
                .body(new IndexResponse(0, e.getMessage()));
        }
    }

    /**
     * Query the indexed codebase.
     */
    @PostMapping("/query")
    public ResponseEntity<RagQueryResponse> query(@RequestParam("q") String question) {
        return queryInternal(question, "default", 5, 0.3);  // Lowered threshold for placeholder embeddings
    }

    private ResponseEntity<RagQueryResponse> queryInternal(String question, String convId, int maxChunks, double threshold) {

        log.info("Query: {}", question);

        try {
            // 1. Embed query
            float[] queryEmbedding = embeddingService.embed(question);
            String embeddingStr = floatArrayToPgVector(queryEmbedding);

            // 2. Find similar chunks - fallback to in-memory (PGVector operator issue with text)
            List<DocumentChunkEntity> allChunks = chunkRepository.findAll();
            List<RetrievedChunk> results = new ArrayList<>();

            for (DocumentChunkEntity e : allChunks) {
                // Parse embedding back from text
                float[] chunkEmb = parsePgVector(e.getEmbedding());
                double similarity = cosineSimilarity(queryEmbedding, chunkEmb);
                if (similarity >= threshold) {
                    results.add(new RetrievedChunk(
                        e.getDocumentId(),
                        e.getContent(),
                        similarity
                    ));
                }
            }

            // 3. Build context from retrieved chunks
            StringBuilder context = new StringBuilder();
            for (int i = 0; i < results.size(); i++) {
                RetrievedChunk r = results.get(i);
                context.append("--- Chunk %d from %s ---\n".formatted(i + 1, r.file()));
                context.append(r.content()).append("\n\n");
            }

            // 4. Ask LLM with context
            String prompt = """
                You are a code expert. Answer the question based ONLY on the provided code snippets.
                If you don't know the answer from the code, say so.

                Question: %s

                Relevant code:
                %s

                Answer (be specific and cite files):
                """.formatted(question, context);

            var chatResponse = minimaxClient.chat(new ChatRequest(
                prompt,
                convId != null ? convId : "default",
                Map.of(), emptyList()
            ));

            return ResponseEntity.ok(new RagQueryResponse(
                chatResponse.message(),
                results,
                chatResponse.usage()
            ));

        } catch (Exception e) {
            log.error("Query failed: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError()
                .body(new RagQueryResponse(
                    "Error: " + e.getMessage(),
                    List.of(), null
                ));
        }
    }

    /**
     * Get index stats.
     */
    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> stats() {
        long count = chunkRepository.count();
        return ResponseEntity.ok(Map.of(
            "indexed_chunks", count,
            "dimension", embeddingService.dimension()
        ));
    }

    /**
     * Clear index.
     */
    @DeleteMapping("/clear")
    public ResponseEntity<Map<String, Object>> clear() {
        chunkRepository.deleteAll();
        return ResponseEntity.ok(Map.of("cleared", true));
    }

    private String detectLanguage(String path) {
        if (path.endsWith(".java")) return "java";
        if (path.endsWith(".kt")) return "kotlin";
        if (path.endsWith(".py")) return "python";
        return "text";
    }

    private String floatArrayToPgVector(float[] arr) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < arr.length; i++) {
            if (i > 0) sb.append(",");
            sb.append(arr[i]);
        }
        sb.append("]");
        return sb.toString();
    }

    private float[] parsePgVector(String str) {
        if (str == null || str.isBlank()) return new float[0];
        String[] parts = str.replace("[", "").replace("]", "").split(",");
        float[] result = new float[parts.length];
        for (int i = 0; i < parts.length; i++) {
            result[i] = Float.parseFloat(parts[i].trim());
        }
        return result;
    }

    private double cosineSimilarity(float[] a, float[] b) {
        if (a.length != b.length) return 0;
        double dotProduct = 0;
        double normA = 0;
        double normB = 0;
        for (int i = 0; i < a.length; i++) {
            dotProduct += a[i] * b[i];
            normA += a[i] * a[i];
            normB += b[i] * b[i];
        }
        return dotProduct / (Math.sqrt(normA) * Math.sqrt(normB) + 1e-10);
    }

    // DTOs
    public record IndexResponse(int chunks, String message) {}

    public record RagQueryRequest(
        String question,
        String conversationId,
        int maxChunks,
        double similarityThreshold
    ) {
        public RagQueryRequest(String question) {
            this(question, "default", 5, 0.7);
        }
    }

    public record RagQueryResponse(
        String answer,
        List<RetrievedChunk> sources,
        ChatResponse.Usage usage
    ) {}

    public record RetrievedChunk(
        String file,
        String content,
        double score
    ) {}

    record StoredChunk(
        String content,
        String file,
        float[] embedding,
        int index
    ) {}
}