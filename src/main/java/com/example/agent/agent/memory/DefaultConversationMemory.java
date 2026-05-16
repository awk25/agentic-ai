package com.example.agent.agent.memory;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

/**
 * In-memory implementation of conversation memory.
 *
 * Used as fallback when Redis is not available.
 * Not suitable for production with multiple instances.
 * NOTE: This is only active when Redis is not available or profile is set.
 */
@Component
@org.springframework.context.annotation.Profile("!redis")
public class DefaultConversationMemory implements ConversationMemory {

    private final Map<String, Conversation> storage = new ConcurrentHashMap<>();

    @Override
    public void saveConversation(Conversation conversation) {
        storage.put(conversation.id(), conversation);
    }

    @Override
    public Optional<Conversation> getConversation(String conversationId) {
        return Optional.ofNullable(storage.get(conversationId));
    }

    @Override
    public void addMessage(String conversationId, Message message) {
        var conversation = storage.computeIfAbsent(
            conversationId,
            id -> new Conversation(id, "Conversation " + id)
        );

        var updated = conversation.addMessage(message);
        storage.put(conversationId, updated);
    }

    @Override
    public List<Message> getHistory(String conversationId, int limit) {
        var conversation = storage.get(conversationId);
        if (conversation == null) {
            return List.of();
        }

        var messages = conversation.messages();
        if (limit > 0 && messages.size() > limit) {
            return messages.subList(messages.size() - limit, messages.size());
        }
        return new ArrayList<>(messages);
    }

    @Override
    public void deleteConversation(String conversationId) {
        storage.remove(conversationId);
    }

    @Override
    public boolean exists(String conversationId) {
        return storage.containsKey(conversationId);
    }
}