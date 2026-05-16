package com.example.agent.tools.common;

import java.util.Map;

/**
 * Simple echo tool for testing.
 * Echoes back the input parameters.
 */
public class EchoTool implements AgentTool {

    @Override
    public String name() {
        return "echo";
    }

    @Override
    public String description() {
        return "Echo back the input message. Useful for testing.";
    }

    @Override
    public String inputSchema() {
        return """
            {
                "type": "object",
                "properties": {
                    "message": {
                        "type": "string",
                        "description": "The message to echo back"
                    }
                },
                "required": ["message"]
            }
            """;
    }

    @Override
    public ToolResult execute(ToolContext context) {
        String message = context.parameters() != null
            ? (String) context.parameters().get("message")
            : null;

        if (message == null) {
            return ToolResult.failure("No message provided");
        }

        return ToolResult.success("Echo: " + message);
    }
}