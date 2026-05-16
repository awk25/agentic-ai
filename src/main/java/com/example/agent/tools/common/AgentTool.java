package com.example.agent.tools.common;

import java.time.Instant;
import java.util.Map;

/**
 * Common interface for all agent tools.
 * Tools are deterministic - they take input and produce output.
 */
public interface AgentTool {

    /**
     * Unique name for the tool.
     */
    String name();

    /**
     * Description of what the tool does.
     */
    String description();

    /**
     * JSON schema describing the tool's input parameters.
     */
    String inputSchema();

    /**
     * Execute the tool with the given context.
     */
    ToolResult execute(ToolContext context);

    /**
     * Whether this tool requires approval before execution.
     */
    default boolean requiresApproval() {
        return false;
    }

    /**
     * Timeout for tool execution in milliseconds.
     */
    default long timeoutMs() {
        return 30000;
    }

    /**
     * Context passed to tool execution.
     */
    record ToolContext(
        String toolName,
        Map<String, Object> parameters,
        Instant timestamp,
        String correlationId
    ) {
        public static ToolContext of(String toolName, Map<String, Object> parameters) {
            return new ToolContext(toolName, parameters, Instant.now(), null);
        }
    }

    /**
     * Result returned from tool execution.
     */
    record ToolResult(
        boolean success,
        String output,
        String error,
        long durationMs,
        Map<String, Object> metadata
    ) {
        public static ToolResult success(String output) {
            return new ToolResult(true, output, null, 0, Map.of());
        }

        public static ToolResult success(String output, long durationMs) {
            return new ToolResult(true, output, null, durationMs, Map.of());
        }

        public static ToolResult failure(String error) {
            return new ToolResult(false, null, error, 0, Map.of());
        }

        public static ToolResult failure(String error, long durationMs) {
            return new ToolResult(false, null, error, durationMs, Map.of());
        }
    }
}