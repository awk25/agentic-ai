package aw.base.agent.api.dto;

import java.util.List;

/**
 * Response for log analysis.
 */
public record LogAnalysisResponse(
    LogStatistics statistics,
    List<LogIssue> issues,
    String analysis,
    List<String> recommendations,
    long analyzedAt,
    int tokensUsed
) {}