package aw.base.agent.rag.chunking;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Code-aware chunking strategy for programming languages.
 */
public class CodeChunkingStrategy implements ChunkingStrategy {

    private static final int MAX_CHUNK_TOKENS = 1500;

    private static final Pattern CLASS_PATTERN = Pattern.compile(
        "(class|interface|enum|record)\\s+(\\w+)"
    );

    @Override
    public List<Chunk> chunk(String text) {
        return chunk(text, Map.of());
    }

    @Override
    public List<Chunk> chunk(String text, Map<String, Object> metadata) {
        if (text == null || text.isBlank()) {
            return List.of();
        }

        String language = (String) metadata.getOrDefault("language", detectLanguage(text));

        return switch (language.toLowerCase()) {
            case "java", "kotlin", "scala" -> chunkJava(text, metadata);
            case "python" -> chunkPython(text, metadata);
            default -> chunkBySize(text, MAX_CHUNK_TOKENS, metadata);
        };
    }

    private List<Chunk> chunkJava(String text, Map<String, Object> metadata) {
        List<Chunk> chunks = new ArrayList<>();
        String sourceFile = (String) metadata.getOrDefault("source_file", "Unknown.java");

        // Split by class definitions
        Matcher classMatcher = CLASS_PATTERN.matcher(text);
        List<int[]> boundaries = new ArrayList<>();

        while (classMatcher.find()) {
            boundaries.add(new int[]{classMatcher.start(), classMatcher.end()});
        }

        if (boundaries.isEmpty()) {
            return chunkBySize(text, MAX_CHUNK_TOKENS, metadata);
        }

        for (int i = 0; i < boundaries.size(); i++) {
            int start = boundaries.get(i)[0];
            int end = (i + 1 < boundaries.size())
                ? boundaries.get(i + 1)[0]
                : text.length();

            String classBody = text.substring(start, end).trim();
            String className = extractClassName(classBody);

            Map<String, Object> chunkMeta = new java.util.HashMap<>(metadata);
            chunkMeta.put("class_name", className);
            chunkMeta.put("source_file", sourceFile);
            chunks.add(new Chunk(classBody, i, chunkMeta));
        }

        return chunks;
    }

    private List<Chunk> chunkPython(String text, Map<String, Object> metadata) {
        Pattern pattern = Pattern.compile("^(class|def)\\s+(\\w+)", Pattern.MULTILINE);
        Matcher matcher = pattern.matcher(text);

        List<int[]> boundaries = new ArrayList<>();
        while (matcher.find()) {
            boundaries.add(new int[]{matcher.start(), matcher.end()});
        }

        if (boundaries.isEmpty()) {
            return chunkBySize(text, MAX_CHUNK_TOKENS, metadata);
        }

        List<Chunk> chunks = new ArrayList<>();

        for (int i = 0; i < boundaries.size(); i++) {
            int start = boundaries.get(i)[0];
            int end = (i + 1 < boundaries.size())
                ? boundaries.get(i + 1)[0]
                : text.length();

            String entity = text.substring(start, end).trim();

            Map<String, Object> chunkMeta = new java.util.HashMap<>(metadata);
            chunkMeta.put("entity_name", extractPythonName(entity));
            chunks.add(new Chunk(entity, i, chunkMeta));
        }

        return chunks;
    }

    private List<Chunk> chunkBySize(String text, int maxTokens, Map<String, Object> metadata) {
        List<Chunk> chunks = new ArrayList<>();
        String[] lines = text.split("\n");

        StringBuilder current = new StringBuilder();
        int index = 0;

        for (String line : lines) {
            current.append(line).append("\n");
            if (estimateTokens(current.toString()) >= maxTokens) {
                if (current.length() > 0) {
                    chunks.add(new Chunk(current.toString().trim(), index++, Map.copyOf(metadata)));
                    current = new StringBuilder();
                }
            }
        }

        if (current.length() > 0) {
            chunks.add(new Chunk(current.toString().trim(), index, Map.copyOf(metadata)));
        }

        return chunks;
    }

    private String detectLanguage(String text) {
        if (text.contains("class ") || text.contains("import java")) return "java";
        if (text.contains("def ") && text.contains(":")) return "python";
        return "text";
    }

    private String extractClassName(String classBody) {
        Matcher m = CLASS_PATTERN.matcher(classBody);
        if (m.find()) {
            return m.group(2);
        }
        return "UnknownClass";
    }

    private String extractPythonName(String entity) {
        Pattern p = Pattern.compile("(class|def)\\s+(\\w+)");
        Matcher m = p.matcher(entity);
        if (m.find()) {
            return m.group(2);
        }
        return "Unknown";
    }

    private int estimateTokens(String text) {
        return text.split("\\s+").length;
    }
}