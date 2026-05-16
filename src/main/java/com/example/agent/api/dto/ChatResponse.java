package com.example.agent.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ChatResponse(
    String message,
    String conversationId,
    String model,
    Usage usage,
    List<ToolCall> toolCalls,
    Map<String, Object> metadata
) {
    public ChatResponse {
        if (message == null) {
            throw new IllegalArgumentException("message cannot be null");
        }
    }

    public record Usage(
        int promptTokens,
        int completionTokens,
        int totalTokens
    ) {
        public static Usage fromTokens(int prompt, int completion) {
            return new Usage(prompt, completion, prompt + completion);
        }
    }

    public record ToolCall(
        String name,
        Map<String, Object> result,
        boolean success
    ) {}
}