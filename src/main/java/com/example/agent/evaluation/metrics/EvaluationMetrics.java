package com.example.agent.evaluation.metrics;

import com.example.agent.evaluation.benchmark.BenchmarkCaseResult;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Centralized metrics for evaluation.
 */
public class EvaluationMetrics {

    // Benchmark metrics
    private final Map<String, BenchmarkStats> benchmarkStats = new ConcurrentHashMap<>();

    public void recordBenchmark(BenchmarkCaseResult result) {
        benchmarkStats.computeIfAbsent(result.testId(), id -> new BenchmarkStats(id))
            .record(result);
    }

    public BenchmarkStats getBenchmarkStats(String testId) {
        return benchmarkStats.get(testId);
    }

    public Map<String, BenchmarkStats> getAllBenchmarkStats() {
        return Map.copyOf(benchmarkStats);
    }

    /**
     * Stats for a single benchmark test.
     */
    public static class BenchmarkStats {
        private final String testId;
        private int totalRuns;
        private int passedRuns;
        private long totalDurationMs;
        private double totalLatencyMs;

        public BenchmarkStats(String testId) {
            this.testId = testId;
        }

        public synchronized void record(BenchmarkCaseResult result) {
            totalRuns++;
            if (result.passed()) {
                passedRuns++;
            }
            totalDurationMs += result.durationMs();
            totalLatencyMs += result.durationMs();
        }

        public String getTestId() {
            return testId;
        }

        public int getTotalRuns() {
            return totalRuns;
        }

        public int getPassedRuns() {
            return passedRuns;
        }

        public int getFailedRuns() {
            return totalRuns - passedRuns;
        }

        public double getPassRate() {
            return totalRuns > 0 ? (double) passedRuns / totalRuns * 100 : 0;
        }

        public double getAverageLatencyMs() {
            return totalRuns > 0 ? totalLatencyMs / totalRuns : 0;
        }

        public long getTotalDurationMs() {
            return totalDurationMs;
        }
    }
}