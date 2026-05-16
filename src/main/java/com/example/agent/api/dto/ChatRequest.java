package com.example.agent.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;
import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ChatRequest(
    String message,
    String conversationId,
    Map<String, Object> options,
    List<ToolCall> toolCalls
) {
    public record ToolCall(
        String name,
        Map<String, Object> arguments
    ) {}
}