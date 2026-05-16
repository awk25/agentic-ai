package com.example.agent.agent.planner;

import com.example.agent.agent.state.AgentState;
import java.util.Map;

/**
 * Default LLM-based planner that uses the language model to generate plans.
 */
public class LlmPlanner implements AgentPlanner {

    private final PlannerPromptGenerator promptGenerator;

    public LlmPlanner(PlannerPromptGenerator promptGenerator) {
        this.promptGenerator = promptGenerator;
    }

    @Override
    public Plan plan(AgentState state, PlannerContext context) {
        // Generate prompt with current state and context
        String prompt = promptGenerator.generate(state, context);

        // TODO: Call LLM to generate plan
        // For now, return a simple response plan
        return new Plan(
            Plan.PlanType.RESPONSE,
            "User request requires direct response",
            "respond",
            Map.of("message", state.userRequest())
        );
    }

    /**
     * Generates prompts for the planner.
     */
    public interface PlannerPromptGenerator {
        String generate(AgentState state, PlannerContext context);
    }
}