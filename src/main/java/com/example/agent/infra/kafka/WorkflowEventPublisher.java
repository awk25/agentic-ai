package com.example.agent.infra.kafka;

/**
 * Event publisher interface for workflow state transitions.
 *
 * Implementations publish agent lifecycle events to external systems.
 */
public interface WorkflowEventPublisher {

    /**
     * Publish a workflow event.
     *
     * @param event the event to publish
     */
    void publish(WorkflowEvent event);

    /**
     * Publish an agent started event.
     *
     * @param conversationId the conversation ID
     * @param requestId the request ID
     */
    default void agentStarted(String conversationId, String requestId) {
        publish(new WorkflowEvent(
            WorkflowEvent.EventType.AGENT_STARTED,
            conversationId,
            requestId
        ));
    }

    /**
     * Publish a step executed event.
     *
     * @param conversationId the conversation ID
     * @param requestId the request ID
     * @param stepNumber the step number
     * @param status the status
     * @param message the message
     */
    default void stepExecuted(String conversationId, String requestId, int stepNumber, String status, String message) {
        publish(new WorkflowEvent(
            WorkflowEvent.EventType.STEP_EXECUTED,
            conversationId,
            requestId,
            stepNumber,
            status,
            message
        ));
    }

    /**
     * Publish a tool invoked event.
     *
     * @param conversationId the conversation ID
     * @param requestId the request ID
     * @param stepNumber the step number
     * @param toolName the tool name
     */
    default void toolInvoked(String conversationId, String requestId, int stepNumber, String toolName) {
        var event = new WorkflowEvent(
            WorkflowEvent.EventType.TOOL_INVOKED,
            conversationId,
            requestId,
            stepNumber,
            "INVOKED",
            toolName
        );
        publish(event);
    }

    /**
     * Publish a tool completed event.
     *
     * @param conversationId the conversation ID
     * @param requestId the request ID
     * @param stepNumber the step number
     * @param toolName the tool name
     * @param durationMs execution duration in milliseconds
     */
    default void toolCompleted(String conversationId, String requestId, int stepNumber, String toolName, long durationMs) {
        var event = new WorkflowEvent(
            WorkflowEvent.EventType.TOOL_COMPLETED,
            conversationId,
            requestId,
            stepNumber,
            "COMPLETED",
            "Tool executed successfully"
        ).withTool(toolName).withMetadata("durationMs", durationMs);
        publish(event);
    }

    /**
     * Publish a tool failed event.
     *
     * @param conversationId the conversation ID
     * @param requestId the request ID
     * @param stepNumber the step number
     * @param toolName the tool name
     * @param error the error message
     */
    default void toolFailed(String conversationId, String requestId, int stepNumber, String toolName, String error) {
        var event = new WorkflowEvent(
            WorkflowEvent.EventType.TOOL_FAILED,
            conversationId,
            requestId,
            stepNumber,
            "FAILED",
            error
        ).withTool(toolName);
        publish(event);
    }

    /**
     * Publish an agent completed event.
     *
     * @param conversationId the conversation ID
     * @param requestId the request ID
     */
    default void agentCompleted(String conversationId, String requestId) {
        publish(new WorkflowEvent(
            WorkflowEvent.EventType.AGENT_COMPLETED,
            conversationId,
            requestId
        ));
    }

    /**
     * Publish an agent failed event.
     *
     * @param conversationId the conversation ID
     * @param requestId the request ID
     * @param error the error message
     */
    default void agentFailed(String conversationId, String requestId, String error) {
        var event = new WorkflowEvent(
            WorkflowEvent.EventType.AGENT_FAILED,
            conversationId,
            requestId,
            null,
            "FAILED",
            error
        );
        publish(event);
    }
}