package com.example.agent.llm.client;

import com.example.agent.api.dto.ChatRequest;
import com.example.agent.api.dto.ChatResponse;
import com.example.agent.infra.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class DefaultLlmClient implements LlmClient {

    private static final Logger log = LoggerFactory.getLogger(DefaultLlmClient.class);

    private final AppProperties appProperties;

    public DefaultLlmClient(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    @Override
    public ChatResponse chat(ChatRequest request) {
        log.info("Processing chat request with message: {}", request.message());

        // TODO: Integrate actual LLM client (Spring AI or direct HTTP to OpenAI/Anthropic)
        // For now, returns a placeholder response
        String responseContent = "I received your message: " + request.message()
            + ". Please configure OPENAI_API_KEY or ANTHROPIC_API_KEY to enable AI responses.";

        return new ChatResponse(
            responseContent,
            request.conversationId() != null ? request.conversationId() : "default",
            appProperties.getLlm().getDefaultModel(),
            new ChatResponse.Usage(0, 0, 0),
            null,
            null
        );
    }

    @Override
    public String streamingChat(ChatRequest request) {
        log.info("Processing streaming chat request with message: {}", request.message());

        // TODO: Implement actual streaming with SSE
        return chat(request).message();
    }
}