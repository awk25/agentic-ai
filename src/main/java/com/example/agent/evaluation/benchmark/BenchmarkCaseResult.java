package com.example.agent.evaluation.benchmark;

/**
 * Result of a single benchmark test case.
 */
public record BenchmarkCaseResult(
    String testId,
    String testName,
    String input,
    String expectedOutput,
    String actualOutput,
    boolean passed,
    long durationMs
) {}