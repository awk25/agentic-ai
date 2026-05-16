package com.example.agent.tools;

import com.example.agent.tools.common.AgentTool;
import com.example.agent.tools.registry.ToolRegistry;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Tool configuration - registers all available tools.
 */
@Configuration
public class ToolConfig {

    @Bean
    public CommandLineRunner registerTools(ToolRegistry toolRegistry, AgentTool echoTool) {
        return args -> {
            toolRegistry.register(echoTool);
        };
    }

    @Bean
    public AgentTool echoTool() {
        return new com.example.agent.tools.common.EchoTool();
    }
}