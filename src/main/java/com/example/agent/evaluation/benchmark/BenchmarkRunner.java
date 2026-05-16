package com.example.agent.evaluation.benchmark;

import com.example.agent.evaluation.metrics.EvaluationMetrics;
import com.example.agent.llm.client.LlmClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Runs benchmark tests against the agent.
 */
public class BenchmarkRunner {

    private static final Logger log = LoggerFactory.getLogger(BenchmarkRunner.class);

    private final LlmClient llmClient;
    private final EvaluationMetrics metrics;

    public BenchmarkRunner(LlmClient llmClient, EvaluationMetrics metrics) {
        this.llmClient = llmClient;
        this.metrics = metrics;
    }

    /**
     * Run a benchmark suite and return results.
     */
    public BenchmarkResults runSuite(BenchmarkSuite suite) {
        log.info("Running benchmark suite: {}", suite.name());
        long startTime = System.currentTimeMillis();

        var results = new java.util.ArrayList<BenchmarkCaseResult>();

        for (var testCase : suite.testCases()) {
            var result = runTestCase(testCase);
            results.add(result);
            metrics.recordBenchmark(result);
        }

        long durationMs = System.currentTimeMillis() - startTime;
        return new BenchmarkResults(suite.name(), results, durationMs, TimeUnit.MILLISECONDS.toSeconds(durationMs));
    }

    /**
     * Run a single test case.
     */
    public BenchmarkCaseResult runTestCase(BenchmarkCase testCase) {
        long startTime = System.currentTimeMillis();

        try {
            String output = llmClient.chat(testCase.input());
            long durationMs = System.currentTimeMillis() - startTime;

            // Simple exact match for now
            // TODO: Add fuzzy matching, embeddings-based similarity
            boolean passed = testCase.expectedOutput() != null
                && output.toLowerCase().contains(testCase.expectedOutput().toLowerCase());

            return new BenchmarkCaseResult(
                testCase.id(),
                testCase.name(),
                testCase.input(),
                testCase.expectedOutput(),
                output,
                passed,
                durationMs
            );
        } catch (Exception e) {
            long durationMs = System.currentTimeMillis() - startTime;
            log.error("Benchmark test case {} failed: {}", testCase.id(), e.getMessage());

            return new BenchmarkCaseResult(
                testCase.id(),
                testCase.name(),
                testCase.input(),
                testCase.expectedOutput(),
                "ERROR: " + e.getMessage(),
                false,
                durationMs
            );
        }
    }

    /**
     * Benchmark suite containing multiple test cases.
     */
    public record BenchmarkSuite(
        String id,
        String name,
        String description,
        List<BenchmarkCase> testCases
    ) {}
}