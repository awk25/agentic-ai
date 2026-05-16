package com.example.agent.tools.registry;

import com.example.agent.tools.common.AgentTool;
import com.example.agent.tools.common.AgentTool.ToolContext;
import com.example.agent.tools.common.AgentTool.ToolResult;
import jakarta.annotation.PostConstruct;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Registry for managing and executing agent tools.
 * Provides tool lookup, permission checking, and execution.
 */
@Component
public class ToolRegistry {

    private static final Logger log = LoggerFactory.getLogger(ToolRegistry.class);

    private final Map<String, AgentTool> tools = new ConcurrentHashMap<>();

    public ToolRegistry() {
        log.info("Tool registry initialized");
    }

    /**
     * Register a tool with the registry.
     */
    public void register(AgentTool tool) {
        if (tool == null || tool.name() == null) {
            throw new IllegalArgumentException("Tool and tool name cannot be null");
        }
        tools.put(tool.name(), tool);
        log.info("Registered tool: {} - {}", tool.name(), tool.description());
    }

    /**
     * Get a tool by name.
     */
    public AgentTool get(String name) {
        return tools.get(name);
    }

    /**
     * List all available tool names.
     */
    public List<String> listTools() {
        return List.copyOf(tools.keySet());
    }

    /**
     * List all available tools.
     */
    public List<AgentTool> getAllTools() {
        return List.copyOf(tools.values());
    }

    /**
     * Check if a tool exists.
     */
    public boolean hasTool(String name) {
        return tools.containsKey(name);
    }

    /**
     * Execute a tool by name with parameters.
     */
    public ToolResult execute(String toolName, ToolContext context) {
        AgentTool tool = tools.get(toolName);
        if (tool == null) {
            log.error("Tool not found: {}", toolName);
            return ToolResult.failure("Tool not found: " + toolName);
        }

        long startTime = System.currentTimeMillis();
        try {
            log.info("Executing tool: {} with params: {}", toolName, context.parameters());
            ToolResult result = tool.execute(context);
            long duration = System.currentTimeMillis() - startTime;
            log.info("Tool {} completed in {}ms, success: {}", toolName, duration, result.success());
            return result;
        } catch (Exception e) {
            long duration = System.currentTimeMillis() - startTime;
            log.error("Tool {} failed: {}", toolName, e.getMessage(), e);
            return ToolResult.failure(e.getMessage(), duration);
        }
    }

    /**
     * Generate tool definitions for LLM function calling.
     */
    public List<ToolDefinition> getToolDefinitions() {
        return tools.values().stream()
            .map(t -> new ToolDefinition(t.name(), t.description(), t.inputSchema()))
            .toList();
    }

    public record ToolDefinition(
        String name,
        String description,
        String inputSchema
    ) {}
}