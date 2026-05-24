package aw.base.agent.api.service;

import aw.base.agent.api.dto.*;
import aw.base.agent.llm.client.MinimaxClient;
import aw.base.agent.api.dto.ChatRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.*;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import java.util.regex.*;
import java.util.stream.*;

/**
 * Service for analyzing application logs.
 */
@Service
public class LogAnalyzerService {

    private static final Logger log = LoggerFactory.getLogger(LogAnalyzerService.class);

    private static final Pattern LOG_PATTERN = Pattern.compile(
        "^(?<timestamp>\\d{4}-\\d{2}-\\d{2}[T ]\\d{2}:\\d{2}:\\d{2}(?:\\.\\d+)?(?:Z|[+-]\\d{4})?)\\s+" +
        "(?<level>ERROR|WARN|INFO|DEBUG|TRACE|FATAL)\\s+" +
        "(?:\\[?(?<thread>[\\w.-]+)\\]?)\\s+" +
        "(?<logger>[\\w.]+)\\s+" +
        "-?\\s*(?<message>.*)$"
    );

    // Alternative log format: 2024-01-15 14:32:01.123 INFO [thread] c.a.c.Controller - message
    private static final Pattern LOG_PATTERN2 = Pattern.compile(
        "^(?<timestamp>\\d{4}-\\d{2}-\\d{2}[T ]\\d{2}:\\d{2}:\\d{2}(?:\\.\\d+)?)\\s+" +
        "(?<level>ERROR|WARN|INFO|DEBUG|TRACE|FATAL)\\s+" +
        "\\[(?<thread>[^\\]]+)\\]\\s+" +
        "(?<logger>[\\w.]+)\\s+" +
        "-\\s*(?<message>.*)$"
    );

    private static final Pattern STACKTRACE_PATTERN = Pattern.compile(
        "\\s+at\\s+([\\w.$]+)\\(([^:]+):(\\d+)\\)"
    );

    // ========== Correlation ID Extraction ==========

    // Patterns for extracting correlation IDs from log messages
    // Format: correlationId=abc123 or traceId:xyz or userId:user@test
    private static final Pattern ANY_CORRELATION_PATTERN = Pattern.compile(
        "(?:correlationId|correlation-id|corr|transactionId|x-request-id)[=:]\\s*([\\w-]+)",
        Pattern.CASE_INSENSITIVE
    );
    private static final Pattern TRACE_PATTERN = Pattern.compile(
        "(?:traceId|trace-id|trace)[=:]\\s*([\\w-]+)",
        Pattern.CASE_INSENSITIVE
    );
    private static final Pattern SPAN_PATTERN = Pattern.compile(
        "(?:spanId|span-id|span)[=:]\\s*([\\w-]+)",
        Pattern.CASE_INSENSITIVE
    );
    private static final Pattern USER_PATTERN = Pattern.compile(
        "(?:userId|user-id|uid)[=:]\\s*([\\w@.-]+)",
        Pattern.CASE_INSENSITIVE
    );

    private final MinimaxClient minimaxClient;

    public LogAnalyzerService(MinimaxClient minimaxClient) {
        this.minimaxClient = minimaxClient;
    }

    /**
     * Analyze logs from a file path.
     */
    public LogAnalysisResponse analyzeFile(String filePath, String question) {
        try {
            String content = Files.readString(Path.of(filePath));
            return analyze(content, question);
        } catch (IOException e) {
            log.error("Failed to read log file: {}", e.getMessage());
            return errorResponse("Failed to read file: " + e.getMessage());
        }
    }

    /**
     * Analyze logs from raw text.
     */
    public LogAnalysisResponse analyze(String logs, String question) {
        try {
            // 1. Parse logs into entries
            List<LogEntry> entries = parseLogs(logs);

            // 2. Calculate statistics
            LogStatistics stats = calculateStatistics(entries);

            // 3. Identify issues
            List<LogIssue> issues = identifyIssues(entries);

            // 4. Group logs by correlation ID
            List<LogTrace> traces = groupTraces(entries);

            // 5. Ask AI for deep analysis with trace context
            String analysis = analyzeWithAI(entries, stats, issues, traces, question);

            // 5. Generate recommendations
            List<String> recommendations = generateRecommendations(issues);

            return new LogAnalysisResponse(
                stats,
                issues,
                traces,
                analysis,
                recommendations,
                System.currentTimeMillis(),
                0
            );

        } catch (Exception e) {
            log.error("Log analysis failed: {}", e.getMessage(), e);
            return errorResponse("Analysis failed: " + e.getMessage());
        }
    }

    /**
     * Parse raw log text into structured entries.
     */
    private List<LogEntry> parseLogs(String logs) {
        List<LogEntry> entries = new ArrayList<>();
        String[] lines = logs.split("\\n");

        String currentException = null;
        int exceptionLine = -1;

        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].trim();
            if (line.isEmpty()) continue;

            // Try primary pattern first, then fallback to alternative
            Matcher matcher = LOG_PATTERN.matcher(line);
            if (!matcher.matches()) {
                matcher = LOG_PATTERN2.matcher(line);
            }

            if (matcher.matches()) {
                // Regular log line
                String timestamp = matcher.group("timestamp");
                String level = matcher.group("level");
                String thread = matcher.group("thread");
                String logger = matcher.group("logger");
                String message = matcher.group("message");

                Instant ts = parseTimestamp(timestamp);
                String exc = message.contains("Exception") || message.contains("Error")
                    ? extractExceptionType(message)
                    : null;

                entries.add(new LogEntry(
                    i + 1,
                    ts,
                    level.toUpperCase(),
                    logger,
                    message,
                    thread,
                    exc,
                    extractCorrelationId(message),
                    extractTraceId(message),
                    extractSpanId(message),
                    extractUserId(message)
                ));
            } else if (currentException != null && line.startsWith("at ")) {
                // Stack trace line
                Matcher stMatcher = STACKTRACE_PATTERN.matcher(line);
                if (stMatcher.matches()) {
                    // Attach to last exception
                    LogEntry last = entries.get(entries.size() - 1);
                    if (last.exception() != null) {
                        entries.set(entries.size() - 1, new LogEntry(
                            last.lineNumber(),
                            last.timestamp(),
                            last.level(),
                            last.logger(),
                            last.message() + "\n  " + line,
                            last.thread(),
                            currentException,
                            last.correlationId(),
                            last.traceId(),
                            last.spanId(),
                            last.userId()
                        ));
                    }
                } else if (line.startsWith("Caused by:")) {
                    currentException = line;
                }
            } else if (line.startsWith("Caused by:")) {
                currentException = line;
            } else if (line.equals(")") || line.startsWith("\t")) {
                // Continue exception
            }
        }

        return entries;
    }

    /**
     * Calculate statistics from log entries.
     */
    private LogStatistics calculateStatistics(List<LogEntry> entries) {
        int errors = 0, warns = 0, infos = 0, debugs = 0;

        long earliest = Long.MAX_VALUE;
        long latest = Long.MIN_VALUE;

        Set<String> uniqueErrors = new HashSet<>();

        for (LogEntry entry : entries) {
            switch (entry.level()) {
                case "ERROR", "FATAL" -> errors++;
                case "WARN" -> warns++;
                case "INFO" -> infos++;
                case "DEBUG", "TRACE" -> debugs++;
            }

            if (entry.timestamp() != null) {
                long ts = entry.timestamp().toEpochMilli();
                earliest = Math.min(earliest, ts);
                latest = Math.max(latest, ts);
            }

            if ("ERROR".equals(entry.level()) && entry.exception() != null) {
                uniqueErrors.add(entry.exception());
            }
        }

        return new LogStatistics(
            entries.size(),
            errors,
            warns,
            infos,
            debugs,
            earliest == Long.MAX_VALUE ? 0 : earliest,
            latest == Long.MIN_VALUE ? 0 : latest,
            new ArrayList<>(uniqueErrors)
        );
    }

    /**
     * Identify issues from log entries.
     */
    private List<LogIssue> identifyIssues(List<LogEntry> entries) {
        List<LogIssue> issues = new ArrayList<>();

        for (LogEntry entry : entries) {
            if (!"ERROR".equals(entry.level()) && !"WARN".equals(entry.level())) {
                continue;
            }

            String category = categorizeIssue(entry.message());
            String cause = inferCause(entry.message());
            String fix = suggestFix(entry.message());

            if ("ERROR".equals(entry.level())) {
                issues.add(new LogIssue(
                    "HIGH",
                    category,
                    entry.message(),
                    entry.lineNumber(),
                    cause,
                    fix,
                    0.9
                ));
            } else if ("WARN".equals(entry.level())) {
                issues.add(new LogIssue(
                    "MEDIUM",
                    category,
                    entry.message(),
                    entry.lineNumber(),
                    cause,
                    fix,
                    0.7
                ));
            }
        }

        // Sort by severity
        issues.sort((a, b) -> {
            int severityCompare = compareSeverity(a.severity(), b.severity());
            return severityCompare != 0 ? severityCompare
                : Double.compare(b.confidence(), a.confidence());
        });

        return issues.stream().limit(20).toList();
    }

    /**
     * Use AI to analyze logs deeply.
     */
    private String analyzeWithAI(List<LogEntry> entries, LogStatistics stats,
                                List<LogIssue> issues, List<LogTrace> traces, String question) {

        // Build context
        StringBuilder context = new StringBuilder();
        context.append("LOG ANALYSIS CONTEXT\n");
        context.append("======================\n\n");

        context.append("SUMMARY:\n");
        context.append("- Total lines: %d\n".formatted(stats.totalLines()));
        context.append("- Errors: %d\n".formatted(stats.errorCount()));
        context.append("- Warnings: %d\n".formatted(stats.warnCount()));
        context.append("- Unique errors: %d\n\n".formatted(stats.uniqueErrors().size()));

        // Add trace information
        if (!traces.isEmpty()) {
            context.append("LOG TRACES (Grouped by correlation ID):\n");
            for (LogTrace trace : traces.stream().limit(5).toList()) {
                context.append("- Trace ID: %s\n".formatted(trace.traceId() != null ? trace.traceId() : trace.correlationId()));
                context.append("  Entries: %d, Errors: %d, Warnings: %d\n".formatted(
                    trace.entryCount(), trace.errorCount(), trace.warnCount()));
                context.append("  Timeline: %s -> %s\n".formatted(
                    trace.firstTimestamp(), trace.lastTimestamp()));
                if (trace.rootCause() != null) {
                    context.append("  Root cause: %s\n\n".formatted(trace.rootCause()));
                }
            }
        }

        context.append("IDENTIFIED ISSUES:\n");
        for (LogIssue issue : issues.stream().limit(10).toList()) {
            context.append("- [%s] Line %d: %s\n".formatted(
                issue.severity(), issue.lineNumber(), issue.description()));
            context.append("  Category: %s\n".formatted(issue.category()));
            context.append("  Possible cause: %s\n\n".formatted(issue.possibleCause()));
        }

        context.append("QUESTION: %s\n\n".formatted(question));
        context.append("Provide a detailed analysis showing the flow of events and root causes.");

        try {
            var response = minimaxClient.chat(new ChatRequest(
                context.toString(),
                "log-analysis",
                Map.of(), List.of()
            ));
            return response.message();
        } catch (Exception e) {
            log.warn("AI analysis failed, returning basic: {}", e.getMessage());
            return "Auto-detected %d issues in %d traces. Review detailed findings above.".formatted(
                issues.size(), traces.size());
        }
    }

    /**
     * Generate recommendations based on issues.
     */
    private List<String> generateRecommendations(List<LogIssue> issues) {
        List<String> recs = new ArrayList<>();

        Map<String, Long> categoryCount = new HashMap<>();
        for (LogIssue issue : issues) {
            categoryCount.merge(issue.category(), 1L, Long::sum);
        }

        // Top issues
        if (!issues.isEmpty()) {
            recs.add("Review HIGH severity issues first: " + issues.get(0).description());
        }

        // Category-based
        if (categoryCount.getOrDefault("Memory", 0L) > 2) {
            recs.add("Multiple memory issues detected - review JVM heap settings");
        }
        if (categoryCount.getOrDefault("Connection", 0L) > 2) {
            recs.add("Connection pool exhaustion - check pool size and cleanup");
        }
        if (categoryCount.getOrDefault("NullPointer", 0L) > 0) {
            recs.add("Null safety issues - add null checks");
        }
        if (categoryCount.getOrDefault("Timeout", 0L) > 0) {
            recs.add("Timeout issues - consider increasing timeout or optimizing query");
        }

        if (recs.isEmpty()) {
            recs.add("No critical issues found - logs appear healthy");
        }

        return recs;
    }

    private LogAnalysisResponse errorResponse(String message) {
        return new LogAnalysisResponse(
            null,
            List.of(),
            List.of(),
            message,
            List.of("Fix underlying issue and retry"),
            System.currentTimeMillis(),
            0
        );
    }

    private Instant parseTimestamp(String ts) {
        try {
            return Instant.parse(ts);
        } catch (Exception e) {
            try {
                return LocalDateTime.parse(ts.replace(" ", "T")).atZone(ZoneOffset.UTC).toInstant();
            } catch (Exception ex) {
                return null;
            }
        }
    }

    private String extractExceptionType(String msg) {
        if (msg.contains("NullPointerException")) return "NullPointerException";
        if (msg.contains("IllegalArgumentException")) return "IllegalArgumentException";
        if (msg.contains("IllegalStateException")) return "IllegalStateException";
        if (msg.contains("TimeoutException")) return "TimeoutException";
        if (msg.contains("ConnectionException")) return "ConnectionException";
        if (msg.contains("OutOfMemoryError")) return "OutOfMemoryError";
        if (msg.contains("SQLException")) return "SQLException";
        return "Exception";
    }

    private String categorizeIssue(String msg) {
        if (msg.toLowerCase().contains("memory") || msg.toLowerCase().contains("heap")) return "Memory";
        if (msg.toLowerCase().contains("connection") || msg.toLowerCase().contains("socket")) return "Connection";
        if (msg.toLowerCase().contains("null")) return "NullPointer";
        if (msg.toLowerCase().contains("timeout")) return "Timeout";
        if (msg.toLowerCase().contains("illegal")) return "InvalidInput";
        if (msg.toLowerCase().contains("parse") || msg.toLowerCase().contains("format")) return "ParseError";
        if (msg.toLowerCase().contains("permission") || msg.toLowerCase().contains("access")) return "Security";
        return "General";
    }

    private String inferCause(String msg) {
        if (msg.contains("OutOfMemory")) return "JVM heap exhausted - increase heap or fix memory leak";
        if (msg.contains("Connection refused")) return "Service unavailable or network issue";
        if (msg.contains("Timeout")) return "Operation taking too long - consider optimization";
        if (msg.contains("NullPointer")) return "Missing null check before operation";
        if (msg.contains("IllegalArgument")) return "Invalid argument passed to method";
        if (msg.contains("SQLException")) return "Database query issue - check connection and query";
        return "Requires further investigation";
    }

    private String suggestFix(String msg) {
        if (msg.contains("OutOfMemory")) return "Increase -Xmx or investigate memory leak";
        if (msg.contains("Connection")) return "Check service availability and connections";
        if (msg.contains("Timeout")) return "Increase timeout or optimize operation";
        if (msg.contains("NullPointer")) return "Add null validation before use";
        if (msg.contains("SQLException")) return "Validate query and database state";
        return "Review stack trace for details";
    }

    private int compareSeverity(String a, String b) {
        return switch (a) {
            case "HIGH" -> switch (b) {
                case "HIGH" -> 0;
                default -> -1;
            };
            case "MEDIUM" -> switch (b) {
                case "HIGH" -> 1;
                case "MEDIUM" -> 0;
                default -> -1;
            };
            default -> 1;
        };
    }

    // ========== Correlation ID Extraction ==========

    private String extractCorrelationId(String msg) {
        return extractFirst(ANY_CORRELATION_PATTERN, msg);
    }

    private String extractTraceId(String msg) {
        return extractFirst(TRACE_PATTERN, msg);
    }

    private String extractSpanId(String msg) {
        return extractFirst(SPAN_PATTERN, msg);
    }

    private String extractUserId(String msg) {
        return extractFirst(USER_PATTERN, msg);
    }

    private String extractFirst(Pattern pattern, String msg) {
        Matcher m = pattern.matcher(msg);
        return m.find() ? m.group(1) : null;
    }

    // ========== Trace Grouping ==========

    /**
     * Group log entries by correlation ID to reconstruct what happened.
     */
    private List<LogTrace> groupTraces(List<LogEntry> entries) {
        // First try grouping by correlationId, then traceId
        Map<String, List<LogEntry>> grouped = new LinkedHashMap<>();

        for (LogEntry entry : entries) {
            String key = entry.correlationId();
            if (key == null) key = entry.traceId();
            if (key == null) key = "untraced-" + entry.lineNumber();

            grouped.computeIfAbsent(key, k -> new ArrayList<>()).add(entry);
        }

        // Build traces
        List<LogTrace> traces = new ArrayList<>();
        for (var entry : grouped.entrySet()) {
            List<LogEntry> traceEntries = entry.getValue();
            if (traceEntries.size() < 2) continue; // Skip single entries

            // Build sequence
            List<String> sequence = new ArrayList<>();
            int errors = 0, warns = 0;
            String firstTs = null, lastTs = null;
            String rootCause = null;

            for (LogEntry e : traceEntries) {
                if (firstTs == null && e.timestamp() != null) {
                    firstTs = e.timestamp().toString();
                }
                if (e.timestamp() != null) {
                    lastTs = e.timestamp().toString();
                }

                switch (e.level()) {
                    case "ERROR", "FATAL" -> {
                        errors++;
                        if (rootCause == null) rootCause = e.message();
                    }
                    case "WARN" -> warns++;
                }

                sequence.add("[%s] %s: %s".formatted(e.level(), e.logger(), e.message()));
            }

            traces.add(new LogTrace(
                entry.getKey(),
                traceEntries.get(0).traceId(),
                firstTs,
                lastTs,
                traceEntries.size(),
                errors,
                warns,
                sequence,
                rootCause
            ));
        }

        // Sort by error count, then size
        traces.sort((a, b) -> {
            int cmp = Integer.compare(b.errorCount(), a.errorCount());
            return cmp != 0 ? cmp : Integer.compare(b.entryCount(), a.entryCount());
        });

        return traces;
    }
}