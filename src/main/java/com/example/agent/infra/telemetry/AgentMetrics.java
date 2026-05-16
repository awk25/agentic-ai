package com.example.agent.infra.telemetry;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.DistributionSummary;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import java.util.concurrent.TimeUnit;

/**
 * Agent-specific metrics for observability.
 *
 * Tracks:
 * - Token usage (input/output)
 * - Latency (planning, execution)
 * - Tool invocations and failures
 * - Agent completions and failures
 */
public class AgentMetrics {

    private static final String METRIC_PREFIX = "agent.";

    private final MeterRegistry registry;

    // Counters
    private final Counter requestsTotal;
    private final Counter responsesTotal;
    private final Counter toolInvocations;
    private final Counter toolFailures;
    private final Counter agentCompletions;
    private final Counter agentFailures;
    private final Counter clarifications;

    // Timers
    private final Timer planningLatency;
    private final Timer executionLatency;
    private final Timer totalLatency;

    // Distribution summaries
    private final DistributionSummary inputTokens;
    private final DistributionSummary outputTokens;
    private final DistributionSummary stepsPerRequest;

    public AgentMetrics(MeterRegistry registry) {
        this.registry = registry;

        // Initialize counters
        this.requestsTotal = Counter.builder(METRIC_PREFIX + "requests.total")
            .description("Total number of agent requests")
            .register(registry);

        this.responsesTotal = Counter.builder(METRIC_PREFIX + "responses.total")
            .description("Total number of agent responses")
            .register(registry);

        this.toolInvocations = Counter.builder(METRIC_PREFIX + "tool.invocations.total")
            .description("Total number of tool invocations")
            .register(registry);

        this.toolFailures = Counter.builder(METRIC_PREFIX + "tool.failures.total")
            .description("Total number of tool failures")
            .register(registry);

        this.agentCompletions = Counter.builder(METRIC_PREFIX + "completions.total")
            .description("Total number of agent completions")
            .register(registry);

        this.agentFailures = Counter.builder(METRIC_PREFIX + "failures.total")
            .description("Total number of agent failures")
            .register(registry);

        this.clarifications = Counter.builder(METRIC_PREFIX + "clarifications.total")
            .description("Total number of clarification requests")
            .register(registry);

        // Initialize timers
        this.planningLatency = Timer.builder(METRIC_PREFIX + "planning.latency")
            .description("Time spent in planning phase")
            .register(registry);

        this.executionLatency = Timer.builder(METRIC_PREFIX + "execution.latency")
            .description("Time spent in execution phase")
            .register(registry);

        this.totalLatency = Timer.builder(METRIC_PREFIX + "total.latency")
            .description("Total request latency")
            .register(registry);

        // Initialize distribution summaries
        this.inputTokens = DistributionSummary.builder(METRIC_PREFIX + "tokens.input")
            .description("Input token count")
            .baseUnit("tokens")
            .register(registry);

        this.outputTokens = DistributionSummary.builder(METRIC_PREFIX + "tokens.output")
            .description("Output token count")
            .baseUnit("tokens")
            .register(registry);

        this.stepsPerRequest = DistributionSummary.builder(METRIC_PREFIX + "steps.per.request")
            .description("Number of steps per request")
            .register(registry);
    }

    // Request tracking
    public void recordRequest() {
        requestsTotal.increment();
    }

    public void recordResponse() {
        responsesTotal.increment();
    }

    // Latency recording
    public void recordPlanningLatency(long durationMs) {
        planningLatency.record(durationMs, TimeUnit.MILLISECONDS);
    }

    public void recordExecutionLatency(String toolName, long durationMs) {
        executionLatency.record(durationMs, TimeUnit.MILLISECONDS);
    }

    public void recordTotalLatency(long durationMs) {
        totalLatency.record(durationMs, TimeUnit.MILLISECONDS);
    }

    // Token recording
    public void recordInputTokens(int tokens) {
        inputTokens.record(tokens);
    }

    public void recordOutputTokens(int tokens) {
        outputTokens.record(tokens);
    }

    // Tool tracking
    public void recordToolInvocation(String toolName) {
        toolInvocations.increment();
    }

    public void recordToolFailure(String toolName) {
        toolFailures.increment();
    }

    // Agent status tracking
    public void recordAgentCompletion() {
        agentCompletions.increment();
    }

    public void recordAgentFailure() {
        agentFailures.increment();
    }

    public void recordClarification() {
        clarifications.increment();
    }

    // Steps tracking
    public void recordSteps(int stepCount) {
        stepsPerRequest.record(stepCount);
    }
}