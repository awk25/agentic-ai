package aw.base.agent.api.dto;

import java.time.Instant;

/**
 * Single log entry parsed from raw log text.
 */
public record LogEntry(
    int lineNumber,
    Instant timestamp,
    String level,
    String logger,
    String message,
    String thread,
    String exception
) {}