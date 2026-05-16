package com.example.agent.infra.telemetry;

import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.SpanKind;
import io.opentelemetry.api.trace.StatusCode;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.context.Context;
import io.opentelemetry.context.Scope;
import java.util.function.Supplier;

/**
 * Utility class for creating and managing distributed traces.
 */
public class Tracing {

    private final Tracer tracer;

    public Tracing(Tracer tracer) {
        this.tracer = tracer;
    }

    /**
     * Start a new span for a method execution.
     */
    public Span startSpan(String name) {
        return startSpan(name, SpanKind.INTERNAL);
    }

    /**
     * Start a new span with specified kind.
     */
    public Span startSpan(String name, SpanKind kind) {
        return tracer.spanBuilder(name)
            .setSpanKind(kind)
            .startSpan();
    }

    /**
     * Start a child span from current context.
     */
    public Span startChildSpan(String name) {
        return tracer.spanBuilder(name)
            .setParent(Context.current())
            .startSpan();
    }

    /**
     * Execute an action within a span, automatically managing scope and completion.
     */
    public <T> T withSpan(String name, Supplier<T> action) {
        Span span = startSpan(name);
        try (Scope scope = span.makeCurrent()) {
            return action.get();
        } catch (Exception e) {
            span.setStatus(StatusCode.ERROR, e.getMessage());
            span.recordException(e);
            throw e;
        } finally {
            span.end();
        }
    }

    /**
     * Execute an action within a span without returning a value.
     */
    public void withSpan(String name, Runnable action) {
        withSpan(name, () -> {
            action.run();
            return null;
        });
    }

    /**
     * Add event to current span.
     */
    public void addEvent(String name) {
        Span.current().addEvent(name);
    }

    /**
     * Set current span status to error.
     */
    public void setError(String message) {
        Span.current().setStatus(StatusCode.ERROR, message);
    }

    /**
     * Record exception to current span.
     */
    public void recordException(Throwable throwable) {
        Span.current().recordException(throwable);
    }

    /**
     * Get current span or null.
     */
    public Span getCurrentSpan() {
        return Span.current();
    }
}