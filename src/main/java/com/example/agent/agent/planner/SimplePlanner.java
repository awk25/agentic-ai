package com.example.agent.agent.planner;

import com.example.agent.agent.state.AgentState;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * Simple default planner that returns a direct response.
 */
@Component
public class SimplePlanner implements AgentPlanner {

    @Override
    public Plan plan(AgentState state, PlannerContext context) {
        // Default: respond to user directly
        return new Plan(
            Plan.PlanType.RESPONSE,
            "Responding to user request",
            "respond",
            Map.of("message", state.userRequest())
        );
    }
}