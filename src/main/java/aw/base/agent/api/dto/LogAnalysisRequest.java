package aw.base.agent.api.dto;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Request for log analysis.
 */
public record LogAnalysisRequest(
    String logs,
    String question,
    Map<String, Object> options
) {
    public LogAnalysisRequest(String logs, String question) {
        this(logs, question, Map.of());
    }

    public LogAnalysisRequest(String logs) {
        this(logs, "Analyze these logs for issues");
    }
}