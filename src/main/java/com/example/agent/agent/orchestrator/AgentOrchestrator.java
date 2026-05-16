package com.example.agent.agent.orchestrator;

import com.example.agent.agent.executor.ToolExecutor;
import com.example.agent.agent.memory.Conversation;
import com.example.agent.agent.memory.ConversationMemory;
import com.example.agent.agent.memory.Message;
import com.example.agent.agent.planner.AgentPlanner;
import com.example.agent.agent.planner.AgentPlanner.Plan;
import com.example.agent.agent.state.AgentState;
import com.example.agent.agent.state.AgentState.AgentStatus;
import com.example.agent.agent.state.AgentState.AgentStep;
import com.example.agent.infra.config.AppProperties;
import com.example.agent.infra.kafka.WorkflowEventPublisher;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Main agent orchestrator that coordinates planning and execution.
 * Maintains the agent loop: plan -> execute -> observe -> repeat.
 *
 * Integrates conversation memory and workflow event publishing.
 */
@Component
public class AgentOrchestrator {

    private static final Logger log = LoggerFactory.getLogger(AgentOrchestrator.class);
    private static final int DEFAULT_HISTORY_LIMIT = 10;

    private final AgentPlanner planner;
    private final ToolExecutor executor;
    private final AppProperties appProperties;
    private final ConversationMemory conversationMemory;
    private final WorkflowEventPublisher eventPublisher;

    public AgentOrchestrator(
            AgentPlanner planner,
            ToolExecutor executor,
            AppProperties appProperties,
            ConversationMemory conversationMemory,
            WorkflowEventPublisher eventPublisher) {
        this.planner = planner;
        this.executor = executor;
        this.appProperties = appProperties;
        this.conversationMemory = conversationMemory;
        this.eventPublisher = eventPublisher;
    }

    /**
     * Execute an agent loop for the given user request.
     */
    public OrchestrationResult execute(String userRequest) {
        return execute(userRequest, null);
    }

    /**
     * Execute an agent loop for the given user request with context.
     */
    public OrchestrationResult execute(String userRequest, OrchestrationContext context) {
        String conversationId = context != null && context.conversationId() != null
            ? context.conversationId()
            : UUID.randomUUID().toString();
        String requestId = UUID.randomUUID().toString();

        log.info("Starting orchestration for conversation: {}, request: {}", conversationId, requestId);

        // Save user message to conversation memory
        conversationMemory.addMessage(conversationId, new Message(
            Message.Role.USER, userRequest
        ));

        // Publish agent started event
        eventPublisher.agentStarted(conversationId, requestId);

        var state = AgentState.create(userRequest);
        var maxIterations = appProperties.getAgent().getMaxIterations();
        var stepCounter = new AtomicInteger(0);

        state = state.withStatus(AgentStatus.PLANNING);

        try {
            while (stepCounter.get() < maxIterations) {
                stepCounter.incrementAndGet();
                log.debug("Orchestration iteration {} for conversation: {}", stepCounter.get(), conversationId);

                // Get conversation history for context
                var history = conversationMemory.getHistory(conversationId, DEFAULT_HISTORY_LIMIT);
                // TODO: Pass history to planner for context

                // Update context
                var plannerContext = new AgentPlanner.PlannerContext(
                    userRequest,
                    "", // tools - to be populated
                    maxIterations
                );

                // Plan next action
                Plan plan = planner.plan(state, plannerContext);

                log.debug("Generated plan: type={}, action={}", plan.type(), plan.action());

                // Execute based on plan type
                state = state.withStatus(AgentStatus.EXECUTING);

                switch (plan.type()) {
                    case TOOL_CALL -> {
                        String toolName = plan.action();
                        eventPublisher.toolInvoked(conversationId, requestId, stepCounter.get(), toolName);

                        long startTime = System.currentTimeMillis();
                        var result = executor.execute(
                            toolName,
                            plan.parameters() != null ? plan.parameters() : java.util.Map.of()
                        );
                        long durationMs = System.currentTimeMillis() - startTime;

                        state = state.addStep(new AgentStep(
                            stepCounter.get(),
                            plan.reasoning(),
                            plan.action() + "(" + plan.parameters() + ")",
                            result.success() ? result.output() : result.error(),
                            java.time.Instant.now(),
                            durationMs,
                            result.success()
                        ));

                        // Save tool result to conversation memory
                        conversationMemory.addMessage(conversationId, new Message(
                            Message.Role.TOOL,
                            toolName + ": " + (result.success() ? result.output() : result.error())
                        ));

                        if (result.success()) {
                            eventPublisher.toolCompleted(conversationId, requestId, stepCounter.get(), toolName, durationMs);
                            eventPublisher.stepExecuted(conversationId, requestId, stepCounter.get(), "SUCCESS", plan.reasoning());
                        } else {
                            eventPublisher.toolFailed(conversationId, requestId, stepCounter.get(), toolName, result.error());
                            state = state.withStatus(AgentStatus.FAILED);
                            return new OrchestrationResult(state, conversationId, "Tool execution failed: " + result.error());
                        }
                    }
                    case RESPONSE -> {
                        String response = plan.reasoning();
                        state = state.addStep(new AgentStep(
                            stepCounter.get(),
                            plan.reasoning(),
                            "respond",
                            "Response generated",
                            java.time.Instant.now(),
                            0,
                            true
                        ));
                        state = state.withStatus(AgentStatus.COMPLETED);

                        // Save assistant response to conversation memory
                        conversationMemory.addMessage(conversationId, new Message(
                            Message.Role.ASSISTANT, response
                        ));

                        // Publish completion events
                        eventPublisher.stepExecuted(conversationId, requestId, stepCounter.get(), "COMPLETED", plan.reasoning());
                        eventPublisher.agentCompleted(conversationId, requestId);

                        return new OrchestrationResult(state, conversationId, response);
                    }
                    case TERMINATE -> {
                        state = state.withStatus(AgentStatus.COMPLETED);
                        eventPublisher.agentCompleted(conversationId, requestId);
                        return new OrchestrationResult(state, conversationId, "Terminated by planner");
                    }
                    case CLARIFICATION -> {
                        state = state.withStatus(AgentStatus.COMPLETED);
                        eventPublisher.stepExecuted(conversationId, requestId, stepCounter.get(), "CLARIFICATION", plan.reasoning());
                        return new OrchestrationResult(state, conversationId, plan.reasoning());
                    }
                }

                state = state.withStatus(AgentStatus.PLANNING);
            }

            // Max iterations reached
            state = state.withStatus(AgentStatus.FAILED);
            eventPublisher.agentFailed(conversationId, requestId, "Max iterations reached: " + maxIterations);
            return new OrchestrationResult(state, conversationId, "Max iterations reached: " + maxIterations);

        } catch (Exception e) {
            log.error("Orchestration failed: {}", e.getMessage(), e);
            state = state.withStatus(AgentStatus.FAILED);
            eventPublisher.agentFailed(conversationId, requestId, e.getMessage());
            return new OrchestrationResult(state, conversationId, "Error: " + e.getMessage());
        }
    }

    /**
     * Get conversation history.
     */
    public java.util.List<Message> getHistory(String conversationId, int limit) {
        return conversationMemory.getHistory(conversationId, limit);
    }

    /**
     * Get or create a conversation.
     */
    public Conversation getConversation(String conversationId) {
        return conversationMemory.getConversation(conversationId)
            .orElseGet(() -> {
                var conv = new Conversation(conversationId, "New Conversation");
                conversationMemory.saveConversation(conv);
                return conv;
            });
    }

    public record OrchestrationResult(
        AgentState finalState,
        String conversationId,
        String result
    ) {}

    public record OrchestrationContext(
        String conversationId,
        java.util.Map<String, Object> parameters
    ) {}
}