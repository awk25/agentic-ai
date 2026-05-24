package aw.base.agent.api.dto;

import java.util.List;

/**
 * Identified issue in logs.
 */
public record LogIssue(
    String severity,
    String category,
    String description,
    int lineNumber,
    String possibleCause,
    String suggestedFix,
    double confidence
) {}