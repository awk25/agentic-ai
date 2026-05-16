package com.example.agent.llm.prompts;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class PromptRegistry {

    private final Map<String, PromptTemplate> templates = new HashMap<>();

    public PromptRegistry() {
        registerDefaults();
    }

    private void registerDefaults() {
        register(new DefaultPromptTemplate(
            "system-chat",
            "You are a helpful AI assistant.",
            Map.of("context", ""),
            List.of()
        ));

        register(new DefaultPromptTemplate(
            "system-agent",
            "You are an autonomous agent that can execute tools to complete user tasks. Available tools: {{tools}}. {{#if instructions}}Additional instructions: {{instructions}}{{/if}}. Always reason step by step.",
            Map.of("tools", "", "instructions", ""),
            List.of("tools")
        ));

        register(new DefaultPromptTemplate(
            "system-rag",
            "You are a helpful AI assistant with access to a knowledge base. Context: {{context}}. {{#if question}}Question: {{question}}{{/if}}",
            Map.of("context", "", "question", ""),
            List.of("context")
        ));
    }

    public void register(PromptTemplate template) {
        templates.put(template.name(), template);
    }

    public PromptTemplate get(String name) {
        return templates.get(name);
    }

    public Map<String, PromptTemplate> all() {
        return Map.copyOf(templates);
    }
}