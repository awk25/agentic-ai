package com.example.agent.agent.memory;

import java.util.List;

/**
 * Conversation memory interface for persistent chat history.
 *
 * Provides methods to save and retrieve conversational context,
 * supporting both short-term and long-term memory patterns.
 */
public interface ConversationMemory {

    /**
     * Save a conversation to persistent storage.
     *
     * @param conversation the conversation to save
     */
    void saveConversation(Conversation conversation);

    /**
     * Retrieve a conversation by ID.
     *
     * @param conversationId the conversation ID
     * @return the conversation if found, empty if not
     */
    java.util.Optional<Conversation> getConversation(String conversationId);

    /**
     * Add a message to an existing conversation.
     *
     * @param conversationId the conversation ID
     * @param message the message to add
     */
    void addMessage(String conversationId, Message message);

    /**
     * Get the message history for a conversation.
     *
     * @param conversationId the conversation ID
     * @param limit maximum number of recent messages to return
     * @return list of messages in chronological order
     */
    List<Message> getHistory(String conversationId, int limit);

    /**
     * Delete a conversation and its messages.
     *
     * @param conversationId the conversation ID
     */
    void deleteConversation(String conversationId);

    /**
     * Check if a conversation exists.
     *
     * @param conversationId the conversation ID
     * @return true if conversation exists
     */
    boolean exists(String conversationId);
}