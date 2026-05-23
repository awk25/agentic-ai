package aw.base.agent.llm.client;

import aw.base.agent.infra.config.AppProperties;
import aw.base.agent.api.dto.ChatRequest;
import aw.base.agent.api.dto.ChatResponse;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * Minimax LLM client implementation.
 */
@Component
public class MinimaxClient implements LlmClient {

    private static final Logger log = LoggerFactory.getLogger(MinimaxClient.class);
    private static final String API_URL = "https://api.minimax.io/anthropic/v1/messages";

    private final AppProperties appProperties;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public MinimaxClient(AppProperties appProperties) {
        this.appProperties = appProperties;
        this.httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(30))
            .build();
        this.objectMapper = new ObjectMapper();
    }

    @Override
    public ChatResponse chat(ChatRequest request) {
        String apiKey = System.getenv("ANTHROPIC_AUTH_TOKEN");

        if (apiKey == null || apiKey.isBlank()) {
            apiKey = appProperties.getLlm().getApiKey();
        }

        if (apiKey == null || apiKey.isBlank()) {
            return new ChatResponse(
                "Minimax API key not configured. Set ANTHROPIC_AUTH_TOKEN environment variable.",
                request.conversationId() != null ? request.conversationId() : "default",
                appProperties.getLlm().getDefaultModel(),
                new ChatResponse.Usage(0, 0, 0),
                List.of(),
                Map.of("error", "missing_credentials")
            );
        }

        try {
            // Anthropic Messages API format via Minimax proxy
            ObjectNode payload = objectMapper.createObjectNode();
            payload.put("model", appProperties.getLlm().getDefaultModel());

            ArrayNode messages = payload.putArray("messages");
            ObjectNode userMsg = messages.addObject();
            userMsg.put("role", "user");
            userMsg.put("content", request.message());

            payload.put("temperature", appProperties.getLlm().getDefaultTemperature());
            payload.put("max_tokens", appProperties.getLlm().getDefaultMaxTokens());

            String requestBody = objectMapper.writeValueAsString(payload);

            HttpRequest httpRequest = HttpRequest.newBuilder()
                .uri(URI.create(API_URL))
                .header("Content-Type", "application/json")
                .header("x-api-key", apiKey)
                .header("anthropic-version", "2023-06-01")
                .timeout(Duration.ofSeconds(120))
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();

            HttpResponse<String> response = httpClient.send(httpRequest,
                HttpResponse.BodyHandlers.ofString());

            log.info("Minimax response status: {}, body: {}", response.statusCode(), response.body());

            if (response.statusCode() != 200 && response.statusCode() != 201) {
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
            log.info("Minimax raw response: {}", response.body());

            // Check for API-level errors in response
            JsonNode baseResp = json.get("base_resp");
            if (baseResp != null) {
                int statusCode = baseResp.get("status_code").asInt(0);
                if (statusCode != 0) {
                    String statusMsg = baseResp.get("status_msg").asText("unknown error");
                    return new ChatResponse(
                        "API error: " + statusCode + " - " + statusMsg,
                        request.conversationId() != null ? request.conversationId() : "default",
                        appProperties.getLlm().getDefaultModel(),
                        new ChatResponse.Usage(0, 0, 0),
                        List.of(),
                        Map.of("error", response.body())
                    );
                }
            }

            // Minimax response format - extract content from content array
            String content = "";
            JsonNode contentArray = json.get("content");
            if (contentArray != null && contentArray.isArray() && contentArray.size() > 0) {
                for (JsonNode item : contentArray) {
                    if ("text".equals(item.get("type").asText())) {
                        content = item.get("text").asText("");
                        break;
                    }
                }
            }
            // Fallback to choices if no content array
            if (content.isEmpty()) {
                JsonNode choices = json.get("choices");
                if (choices != null && choices.isArray() && choices.size() > 0) {
                    JsonNode firstChoice = choices.get(0);
                    if (firstChoice.has("message")) {
                        JsonNode msg = firstChoice.get("message");
                        if (msg.has("content")) {
                            content = msg.get("content").asText("");
                        }
                    }
                }
            }
            log.info("Parsed content: {}", content);

            // Usage - safe access
            JsonNode usage = json.get("usage");
            int inputTokens = 0;
            int outputTokens = 0;
            if (usage != null && !usage.isNull()) {
                inputTokens = usage.has("input_tokens") ? usage.get("input_tokens").asInt(0) : 0;
                outputTokens = usage.has("output_tokens") ? usage.get("output_tokens").asInt(0) : 0;
            }
            int totalTokens = inputTokens + outputTokens;

            return new ChatResponse(
                content,
                request.conversationId() != null ? request.conversationId() : "default",
                appProperties.getLlm().getDefaultModel(),
                new ChatResponse.Usage(inputTokens, outputTokens, totalTokens),
                List.of(),
                Map.of()
            );

        } catch (InterruptedException e) {
            log.error("Minimax chat failed: {}", e.getMessage(), e);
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
            log.error("Minimax chat failed: {}", e.getMessage(), e);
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
        return chat(request).message();
    }
}