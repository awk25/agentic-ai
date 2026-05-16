package com.example.agent.infra.kafka;

import java.time.Instant;
import java.util.Map;

/**
 * Workflow event for agent state transitions.
 *
 * Emitted when agents start, execute steps, complete, or fail.
 */
public record WorkflowEvent(
    String eventId,
    EventType type,
    String conversationId,
    String requestId,
    Integer stepNumber,
    String toolName,
    String status,
    String message,
    Map<String, Object> metadata,
    Instant timestamp
) {
    public WorkflowEvent(EventType type, String conversationId, String requestId) {
        this(
            java.util.UUID.randomUUID().toString(),
            type,
            conversationId,
            requestId,
            null,
            null,
            null,
            null,
            Map.of(),
            Instant.now()
        );
    }

    public WorkflowEvent(
            EventType type,
            String conversationId,
            String requestId,
            Integer stepNumber,
            String status,
            String message
    ) {
        this(
            java.util.UUID.randomUUID().toString(),
            type,
            conversationId,
            requestId,
            stepNumber,
            null,
            status,
            message,
            Map.of(),
            Instant.now()
        );
    }

    public WorkflowEvent withTool(String toolName) {
        return new WorkflowEvent(
            eventId,
            type,
            conversationId,
            requestId,
            stepNumber,
            toolName,
            status,
            message,
            metadata,
            timestamp
        );
    }

    public WorkflowEvent withMetadata(String key, Object value) {
        var newMetadata = new java.util.HashMap<>(metadata());
        newMetadata.put(key, value);
        return new WorkflowEvent(
            eventId,
            type,
            conversationId,
            requestId,
            stepNumber,
            toolName,
            status,
            message,
            newMetadata,
            timestamp
        );
    }

    public enum EventType {
        AGENT_STARTED,
        STEP_EXECUTED,
        TOOL_INVOKED,
        TOOL_COMPLETED,
        TOOL_FAILED,
        AGENT_COMPLETED,
        AGENT_FAILED,
        CLARIFICATION_REQUESTED
    }
}