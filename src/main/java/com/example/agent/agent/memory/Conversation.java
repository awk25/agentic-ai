package com.example.agent.agent.memory;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Represents a conversation with messages and metadata.
 */
public record Conversation(
    String id,
    String title,
    List<Message> messages,
    Map<String, Object> metadata,
    Instant createdAt,
    Instant updatedAt
) {
    public Conversation(String id, String title) {
        this(
            id,
            title,
            new ArrayList<>(),
            new ConcurrentHashMap<>(),
            Instant.now(),
            Instant.now()
        );
    }

    public Conversation withTitle(String title) {
        return new Conversation(
            id(),
            title(),
            messages(),
            metadata(),
            createdAt(),
            Instant.now()
        );
    }

    public Conversation withMetadata(String key, Object value) {
        var newMetadata = new ConcurrentHashMap<>(metadata());
        newMetadata.put(key, value);
        return new Conversation(
            id(),
            title(),
            messages(),
            newMetadata,
            createdAt(),
            Instant.now()
        );
    }

    public Conversation addMessage(Message message) {
        var newMessages = new ArrayList<>(messages());
        newMessages.add(message);
        return new Conversation(
            id(),
            title(),
            newMessages,
            metadata(),
            createdAt(),
            Instant.now()
        );
    }
}