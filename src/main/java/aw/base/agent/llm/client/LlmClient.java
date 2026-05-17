package aw.base.agent.llm.client;

import aw.base.agent.api.dto.ChatRequest;
import aw.base.agent.api.dto.ChatResponse;

public interface LlmClient {

    ChatResponse chat(ChatRequest request);

    String streamingChat(ChatRequest request);

    // Extension methods via default
    default String chat(String message) {
        return chat(new ChatRequest(message, null, null, null)).message();
    }

    default String chat(String message, String conversationId) {
        return chat(new ChatRequest(message, conversationId, null, null)).message();
    }
}