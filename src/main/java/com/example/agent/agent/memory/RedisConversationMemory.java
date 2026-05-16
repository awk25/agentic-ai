package com.example.agent.agent.memory;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

/**
 * Redis-backed implementation of conversation memory.
 *
 * Uses StringRedisTemplate for JSON serialization with TTL support.
 * Key pattern: conversation:{id}
 */
@Component
public class RedisConversationMemory implements ConversationMemory {

    private static final Logger log = LoggerFactory.getLogger(RedisConversationMemory.class);
    private static final String MESSAGES_KEY = "conversation:%s:messages";
    private static final String METADATA_KEY = "conversation:%s:metadata";

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final Duration defaultTtl;

    public RedisConversationMemory(
            StringRedisTemplate redisTemplate,
            @Value("${app.memory.ttl:7d}") Duration ttl) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
        this.defaultTtl = ttl;
    }

    @Override
    public void saveConversation(Conversation conversation) {
        try {
            // Save metadata
            String metadataJson = objectMapper.writeValueAsString(conversation.metadata());
            redisTemplate.opsForValue().set(
                String.format(METADATA_KEY, conversation.id()),
                metadataJson,
                defaultTtl
            );

            // Save messages
            String messagesJson = objectMapper.writeValueAsString(conversation.messages());
            redisTemplate.opsForValue().set(
                String.format(MESSAGES_KEY, conversation.id()),
                messagesJson,
                defaultTtl
            );

            log.debug("Saved conversation: {}", conversation.id());
        } catch (JsonProcessingException e) {
            log.error("Failed to serialize conversation: {}", conversation.id(), e);
            throw new RuntimeException("Failed to save conversation", e);
        }
    }

    @Override
    public Optional<Conversation> getConversation(String conversationId) {
        String metadataJson = redisTemplate.opsForValue().get(String.format(METADATA_KEY, conversationId));
        String messagesJson = redisTemplate.opsForValue().get(String.format(MESSAGES_KEY, conversationId));

        if (metadataJson == null && messagesJson == null) {
            return Optional.empty();
        }

        try {
            Map<String, Object> metadata = metadataJson != null
                ? objectMapper.readValue(metadataJson, new TypeReference<Map<String, Object>>() {})
                : new HashMap<>();

            List<Message> messages = messagesJson != null
                ? objectMapper.readValue(messagesJson, new TypeReference<List<Message>>() {})
                : new ArrayList<>();

            // Extract title from metadata or use default
            String title = (String) metadata.getOrDefault("title", "Conversation " + conversationId);

            return Optional.of(new Conversation(
                conversationId,
                title,
                messages,
                metadata,
                messages.isEmpty() ? java.time.Instant.now() : messages.get(0).timestamp(),
                messages.isEmpty() ? java.time.Instant.now() : messages.get(messages.size() - 1).timestamp()
            ));
        } catch (JsonProcessingException e) {
            log.error("Failed to deserialize conversation: {}", conversationId, e);
            return Optional.empty();
        }
    }

    @Override
    public void addMessage(String conversationId, Message message) {
        var conversation = getConversation(conversationId)
            .orElse(new Conversation(conversationId, "Conversation " + conversationId));

        var updated = conversation.addMessage(message);
        saveConversation(updated);

        log.debug("Added message to conversation: {}", conversationId);
    }

    @Override
    public List<Message> getHistory(String conversationId, int limit) {
        var conversation = getConversation(conversationId);
        if (conversation.isEmpty()) {
            return List.of();
        }

        var messages = conversation.get().messages();
        if (limit > 0 && messages.size() > limit) {
            return messages.subList(messages.size() - limit, messages.size());
        }
        return new ArrayList<>(messages);
    }

    @Override
    public void deleteConversation(String conversationId) {
        redisTemplate.delete(String.format(METADATA_KEY, conversationId));
        redisTemplate.delete(String.format(MESSAGES_KEY, conversationId));
        log.debug("Deleted conversation: {}", conversationId);
    }

    @Override
    public boolean exists(String conversationId) {
        return Boolean.TRUE.equals(
            redisTemplate.hasKey(String.format(METADATA_KEY, conversationId))
        );
    }
}