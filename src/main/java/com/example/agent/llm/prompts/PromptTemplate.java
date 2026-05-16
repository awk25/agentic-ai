package com.example.agent.llm.prompts;

import java.util.List;
import java.util.Map;

public interface PromptTemplate {

    String name();

    String template();

    Map<String, Object> defaultParameters();

    List<String> requiredVariables();

    default String render(Map<String, Object> variables) {
        String result = template();
        for (Map.Entry<String, Object> entry : variables.entrySet()) {
            result = result.replace("{{" + entry.getKey() + "}}", String.valueOf(entry.getValue()));
        }
        return result;
    }
}