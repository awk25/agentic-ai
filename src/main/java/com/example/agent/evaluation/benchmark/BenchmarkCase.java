package com.example.agent.evaluation.benchmark;

import java.util.List;
import java.util.Map;

/**
 * Represents a single benchmark test case.
 */
public record BenchmarkCase(
    String id,
    String name,
    String description,
    String input,
    String expectedOutput,
    Map<String, Object> parameters,
    double weight
) {
    public BenchmarkCase(String id, String name, String description, String input, String expectedOutput) {
        this(id, name, description, input, expectedOutput, Map.of(), 1.0);
    }
}