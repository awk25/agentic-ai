package com.example.agent.agent.state;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Represents the state of an agent execution.
 * Contains user request, intermediate steps, tool outputs, and metadata.
 */
public record AgentState(
    String id,
    String userRequest,
    List<AgentStep> steps,
    String currentPlan,
    AgentStatus status,
    Instant createdAt,
    Instant updatedAt,
    TokenUsage tokenUsage,
    Map<String, Object> metadata
) {
    public AgentState {
        if (steps == null) steps = List.of();
        if (createdAt == null) createdAt = Instant.now();
        if (updatedAt == null) updatedAt = Instant.now();
        if (metadata == null) metadata = Map.of();
        if (tokenUsage == null) tokenUsage = new TokenUsage(0, 0, 0);
    }

    public record AgentStep(
        int stepNumber,
        String reasoning,
        String action,
        String observation,
        Instant timestamp,
        long durationMs,
        boolean success
    ) {}

    public enum AgentStatus {
        PENDING,
        PLANNING,
        EXECUTING,
        OBSERVING,
        COMPLETED,
        FAILED,
        CANCELLED
    }

    public record TokenUsage(
        int promptTokens,
        int completionTokens,
        int totalTokens
    ) {
        public TokenUsage add(TokenUsage other) {
            return new TokenUsage(
                promptTokens + other.promptTokens,
                completionTokens + other.completionTokens,
                totalTokens + other.totalTokens
            );
        }
    }

    public static AgentState create(String userRequest) {
        return new AgentState(
            java.util.UUID.randomUUID().toString(),
            userRequest,
            List.of(),
            null,
            AgentStatus.PENDING,
            Instant.now(),
            Instant.now(),
            new TokenUsage(0, 0, 0),
            Map.of()
        );
    }

    public AgentState withStatus(AgentStatus status) {
        return new AgentState(
            id, userRequest, steps, currentPlan, status,
            createdAt, Instant.now(), tokenUsage, metadata
        );
    }

    public AgentState addStep(AgentStep step) {
        var newSteps = new ArrayList<>(this.steps);
        newSteps.add(step);
        return new AgentState(
            id, userRequest, newSteps, currentPlan, status,
            createdAt, Instant.now(), tokenUsage, metadata
        );
    }
}