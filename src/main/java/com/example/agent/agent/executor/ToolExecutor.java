package com.example.agent.agent.executor;

import com.example.agent.agent.state.AgentState.AgentStep;
import com.example.agent.agent.state.AgentState.AgentStatus;
import com.example.agent.agent.state.AgentState.TokenUsage;
import com.example.agent.tools.common.AgentTool.ToolContext;
import com.example.agent.tools.common.AgentTool.ToolResult;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Executes agent plans and tools.
 * Handles tool invocation and observation capture.
 */
@Component
public class ToolExecutor {

    private static final Logger log = LoggerFactory.getLogger(ToolExecutor.class);

    private final ToolExecutorImpl executor;

    public ToolExecutor(ToolExecutorImpl executor) {
        this.executor = executor;
    }

    /**
     * Execute a tool call and capture the result.
     */
    public ExecutionResult execute(String toolName, java.util.Map<String, Object> parameters) {
        long startTime = System.currentTimeMillis();
        try {
            ToolContext context = ToolContext.of(toolName, parameters);
            ToolResult result = executor.executeTool(toolName, context);

            return new ExecutionResult(
                result.success(),
                result.output(),
                result.error(),
                System.currentTimeMillis() - startTime
            );
        } catch (Exception e) {
            log.error("Execution failed for tool {}: {}", toolName, e.getMessage(), e);
            return new ExecutionResult(
                false,
                null,
                e.getMessage(),
                System.currentTimeMillis() - startTime
            );
        }
    }

    public record ExecutionResult(
        boolean success,
        String output,
        String error,
        long durationMs
    ) {}

    public interface ToolExecutorImpl {
        ToolResult executeTool(String toolName, ToolContext context);
    }
}