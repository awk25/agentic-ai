package com.example.agent.agent.memory;

import java.time.Instant;

/**
 * Represents a single message in a conversation.
 */
public record Message(
    String id,
    Role role,
    String content,
    Instant timestamp,
    String model,
    Integer inputTokens,
    Integer outputTokens
) {
    public Message(Role role, String content) {
        this(
            java.util.UUID.randomUUID().toString(),
            role,
            content,
            Instant.now(),
            null,
            null,
            null
        );
    }

    public Message(Role role, String content, String model, int inputTokens, int outputTokens) {
        this(
            java.util.UUID.randomUUID().toString(),
            role,
            content,
            Instant.now(),
            model,
            inputTokens,
            outputTokens
        );
    }

    public enum Role {
        USER,
        ASSISTANT,
        SYSTEM,
        TOOL
    }
}