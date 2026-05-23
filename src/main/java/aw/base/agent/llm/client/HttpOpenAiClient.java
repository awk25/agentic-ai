package aw.base.agent.llm.client;

import aw.base.agent.infra.config.AppProperties;
import aw.base.agent.api.dto.ChatRequest;
import aw.base.agent.api.dto.ChatResponse;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * HTTP-based OpenAI client implementation.
 * Uses Java's built-in HTTP client (Java 11+).
 */
@Component
@org.springframework.context.annotation.Profile("openai")
@ConditionalOnProperty(prefix = "app.llm", name = "provider", havingValue = "openai")
public class HttpOpenAiClient implements LlmClient {

    private static final Logger log = LoggerFactory.getLogger(HttpOpenAiClient.class);
    private static final String OPENAI_API_URL = "https://api.openai.com/v1/chat/completions";

    private final AppProperties appProperties;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public HttpOpenAiClient(AppProperties appProperties) {
        this.appProperties = appProperties;
        this.httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(30))
            .build();
        this.objectMapper = new ObjectMapper();
    }

    @Override
    public ChatResponse chat(ChatRequest request) {
        String apiKey = System.getenv("OPENAI_API_KEY");

        if (apiKey == null || apiKey.isBlank()) {
            return new ChatResponse(
                "OpenAI API key not configured. Set OPENAI_API_KEY environment variable.",
                request.conversationId() != null ? request.conversationId() : "default",
                appProperties.getLlm().getDefaultModel(),
                new ChatResponse.Usage(0, 0, 0),
                List.of(),
                Map.of()
            );
        }

        try {
            var payload = Map.of(
                "model", appProperties.getLlm().getDefaultModel(),
                "messages", new Object[]{
                    Map.of("role", "user", "content", request.message())
                },
                "temperature", appProperties.getLlm().getDefaultTemperature(),
                "max_tokens", appProperties.getLlm().getDefaultMaxTokens()
            );

            String requestBody = objectMapper.writeValueAsString(payload);

            HttpRequest httpRequest = HttpRequest.newBuilder()
                .uri(URI.create(OPENAI_API_URL))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + apiKey)
                .timeout(Duration.ofSeconds(60))
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();

            HttpResponse<String> response = httpClient.send(httpRequest,
                HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() != 200) {
                log.error("OpenAI API error: {} - {}", response.statusCode(), response.body());
                return new ChatResponse(
                    "API error: " + response.statusCode(),
                    request.conversationId() != null ? request.conversationId() : "default",
                    appProperties.getLlm().getDefaultModel(),
                    new ChatResponse.Usage(0, 0, 0),
                    List.of(),
                    Map.of("error", response.body())
                );
            }

            JsonNode json = objectMapper.readTree(response.body());
            String content = json.at("/choices/0/message/content").asText();
            JsonNode usage = json.get("usage");

            int inputTokens = usage != null ? usage.get("prompt_tokens").asInt() : 0;
            int outputTokens = usage != null ? usage.get("completion_tokens").asInt() : 0;
            int totalTokens = usage != null ? usage.get("total_tokens").asInt() : 0;

            return new ChatResponse(
                content,
                request.conversationId() != null ? request.conversationId() : "default",
                appProperties.getLlm().getDefaultModel(),
                new ChatResponse.Usage(inputTokens, outputTokens, totalTokens),
                List.of(),
                Map.of()
            );

        } catch (IOException | InterruptedException e) {
            log.error("OpenAI chat failed: {}", e.getMessage(), e);
            Thread.currentThread().interrupt();
            return new ChatResponse(
                "Error: " + e.getMessage(),
                request.conversationId() != null ? request.conversationId() : "default",
                appProperties.getLlm().getDefaultModel(),
                new ChatResponse.Usage(0, 0, 0),
                List.of(),
                Map.of()
            );
        } catch (Exception e) {
            log.error("OpenAI chat failed: {}", e.getMessage(), e);
            return new ChatResponse(
                "Error: " + e.getMessage(),
                request.conversationId() != null ? request.conversationId() : "default",
                appProperties.getLlm().getDefaultModel(),
                new ChatResponse.Usage(0, 0, 0),
                List.of(),
                Map.of()
            );
        }
    }

    @Override
    public String streamingChat(ChatRequest request) {
        // For now, return non-streaming response
        // TODO: Implement SSE streaming
        return chat(request).message();
    }
}