package com.example.agent.evaluation.benchmark;

import java.util.List;

/**
 * Results from running a benchmark suite.
 */
public record BenchmarkResults(
    String suiteName,
    List<BenchmarkCaseResult> testResults,
    long durationMs,
    long durationSeconds
) {
    public int totalTests() {
        return testResults.size();
    }

    public int passedTests() {
        return (int) testResults.stream().filter(BenchmarkCaseResult::passed).count();
    }

    public int failedTests() {
        return (int) testResults.stream().filter(r -> !r.passed()).count();
    }

    public double passRate() {
        return totalTests() > 0 ? (double) passedTests() / totalTests() * 100 : 0;
    }

    public double averageLatencyMs() {
        return testResults.stream()
            .mapToLong(BenchmarkCaseResult::durationMs)
            .average()
            .orElse(0);
    }
}