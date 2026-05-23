package aw.base.agent.rag.embedding;

import aw.base.agent.infra.config.AppProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * Minimax text embeddings service.
 */
@Component
@Primary
public class MinimaxEmbeddingService implements EmbeddingService {

    private static final Logger log = LoggerFactory.getLogger(MinimaxEmbeddingService.class);
    private static final String EMBEDDING_API_URL = "https://api.minimax.io/v1/text/embeddings";

    private final AppProperties appProperties;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public MinimaxEmbeddingService(AppProperties appProperties) {
        this.appProperties = appProperties;
        this.httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(30))
            .build();
        this.objectMapper = new ObjectMapper();
    }

    @Override
    public float[] embed(String text) {
        String apiKey = System.getenv("ANTHROPIC_AUTH_TOKEN");
        if (apiKey == null || apiKey.isBlank()) {
            apiKey = appProperties.getLlm().getApiKey();
        }

        if (apiKey == null || apiKey.isBlank()) {
            log.warn("No API key configured, using placeholder embeddings");
            return placeholderEmbed(text);
        }

        try {
            var payload = new ObjectMapper().createObjectNode();
            payload.put("model", "emostar-embed-text-001");
            payload.put("text", text);

            String requestBody = objectMapper.writeValueAsString(payload);

            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(EMBEDDING_API_URL))
                .header("Content-Type", "application/json")
                .header("x-api-key", apiKey)
                .header("anthropic-version", "2023-06-01")
                .timeout(Duration.ofSeconds(60))
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();

            HttpResponse<String> response = httpClient.send(request,
                HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() != 200) {
                log.warn("Embedding API error: {} - {}, using placeholder",
                    response.statusCode(), response.body());
                return placeholderEmbed(text);
            }

            JsonNode json = objectMapper.readTree(response.body());
            JsonNode embeddingArray = json.at("/data/0/embedding");

            if (embeddingArray.isNull() || !embeddingArray.isArray()) {
                return placeholderEmbed(text);
            }

            float[] result = new float[embeddingArray.size()];
            for (int i = 0; i < embeddingArray.size(); i++) {
                result[i] = (float) embeddingArray.get(i).asDouble();
            }
            return result;

        } catch (Exception e) {
            log.warn("Embedding failed: {}, using placeholder", e.getMessage());
            return placeholderEmbed(text);
        }
    }

    @Override
    public float[][] embedBatch(Iterable<String> texts) {
        List<float[]> results = new ArrayList<>();
        for (String text : texts) {
            results.add(embed(text));
        }
        return results.toArray(new float[0][]);
    }

    @Override
    public int dimension() {
        // Standard for emostar-embed-text-001
        return 1024;
    }

    private float[] placeholderEmbed(String text) {
        int dim = 1024;
        float[] embedding = new float[dim];
        if (text != null && !text.isEmpty()) {
            int hash = text.hashCode();
            for (int i = 0; i < dim; i++) {
                embedding[i] = (float) Math.sin((hash + i) * 0.1f) * 0.1f;
            }
        }
        return embedding;
    }
}