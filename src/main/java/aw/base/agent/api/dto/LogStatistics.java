package aw.base.agent.api.dto;

import java.util.List;

/**
 * Summary statistics of log analysis.
 */
public record LogStatistics(
    int totalLines,
    int errorCount,
    int warnCount,
    int infoCount,
    int debugCount,
    long earliestTimestamp,
    long latestTimestamp,
    List<String> uniqueErrors
) {}