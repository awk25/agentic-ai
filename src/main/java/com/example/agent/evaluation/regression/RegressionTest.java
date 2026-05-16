package com.example.agent.evaluation.regression;

import java.util.List;

/**
 * Regression test for detecting performance degradation.
 */
public record RegressionTest(
    String id,
    String name,
    String description,
    List<RegressionThreshold> thresholds
) {
    public record RegressionThreshold(
        String metricName,
        double maxRegressionPercent,
        double tolerance
    ) {}
}