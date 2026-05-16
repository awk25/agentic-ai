package com.example.agent.infra.telemetry;

import io.micrometer.observation.ObservationRegistry;
import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.api.trace.propagation.W3CTraceContextPropagator;
import io.opentelemetry.context.propagation.ContextPropagators;
import io.opentelemetry.sdk.OpenTelemetrySdk;
import io.opentelemetry.sdk.trace.SdkTracerProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * OpenTelemetry configuration for distributed tracing and metrics.
 * Uses Micrometer for metrics and OpenTelemetry for tracing.
 */
@Configuration
@ConditionalOnProperty(prefix = "app.telemetry", name = "enabled", havingValue = "true", matchIfMissing = true)
@EnableConfigurationProperties(TelemetryProperties.class)
public class TelemetryConfig {

    private static final Logger log = LoggerFactory.getLogger(TelemetryConfig.class);

    @Bean
    public OpenTelemetry openTelemetry(TelemetryProperties properties) {
        SdkTracerProvider tracerProvider = SdkTracerProvider.builder().build();

        OpenTelemetrySdk sdk = OpenTelemetrySdk.builder()
            .setTracerProvider(tracerProvider)
            .setPropagators(ContextPropagators.create(
                W3CTraceContextPropagator.getInstance()
            ))
            .build();

        // Register shutdown hook
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            sdk.close();
            tracerProvider.close();
            log.info("OpenTelemetry shut down");
        }));

        log.info("OpenTelemetry initialized - service: agentic-ai, environment: {}",
            properties.getEnvironment());

        return sdk;
    }

    @Bean
    public Tracer tracer(OpenTelemetry openTelemetry, TelemetryProperties properties) {
        return openTelemetry.getTracer("agentic-ai", properties.getServiceVersion());
    }

    @Bean
    public ObservationRegistry observationRegistry() {
        return ObservationRegistry.create();
    }

    @Bean
    public AgentMetrics agentMetrics(io.micrometer.core.instrument.MeterRegistry meterRegistry) {
        return new AgentMetrics(meterRegistry);
    }
}