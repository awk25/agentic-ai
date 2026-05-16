package com.example.agent.llm.prompts;

import java.util.List;
import java.util.Map;

public record DefaultPromptTemplate(
    String name,
    String template,
    Map<String, Object> defaultParameters,
    List<String> requiredVariables
) implements PromptTemplate {

    public DefaultPromptTemplate(String name, String template) {
        this(name, template, Map.of(), List.of());
    }

    public DefaultPromptTemplate(String name, String template, List<String> requiredVariables) {
        this(name, template, Map.of(), requiredVariables);
    }
}