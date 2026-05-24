package aw.base.agent.api.dto;

import java.util.List;

/**
 * A sequence of related logs connected by correlation ID.
 */
public record LogTrace(
    String correlationId,
    String traceId,
    String firstTimestamp,
    String lastTimestamp,
    int entryCount,
    int errorCount,
    int warnCount,
    List<String> sequence,
    String rootCause
) {}