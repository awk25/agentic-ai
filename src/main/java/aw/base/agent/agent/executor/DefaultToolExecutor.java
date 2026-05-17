package aw.base.agent.agent.executor;

import aw.base.agent.tools.common.AgentTool.ToolContext;
import aw.base.agent.tools.common.AgentTool.ToolResult;
import aw.base.agent.tools.registry.ToolRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Default implementation of tool executor using the tool registry.
 */
@Component
public class DefaultToolExecutor implements ToolExecutor.ToolExecutorImpl {

    private static final Logger log = LoggerFactory.getLogger(DefaultToolExecutor.class);

    private final ToolRegistry toolRegistry;

    public DefaultToolExecutor(ToolRegistry toolRegistry) {
        this.toolRegistry = toolRegistry;
    }

    @Override
    public ToolResult executeTool(String toolName, ToolContext context) {
        if (!toolRegistry.hasTool(toolName)) {
            log.warn("Tool not found in registry: {}", toolName);
            return ToolResult.failure("Tool not found: " + toolName);
        }

        return toolRegistry.execute(toolName, context);
    }
}