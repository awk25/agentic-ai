package com.example.agent.infra.telemetry;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryConfig;
import io.github.resilience4j.retry.RetryRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * Resilience configuration for retry policies and circuit breakers.
 */
@Configuration
@ConditionalOnProperty(prefix = "app.resilience", name = "enabled", havingValue = "true", matchIfMissing = true)
@EnableConfigurationProperties(ResilienceProperties.class)
public class ResilienceConfig {

    private static final Logger log = LoggerFactory.getLogger(ResilienceConfig.class);

    @Bean
    public RetryRegistry retryRegistry(ResilienceProperties properties) {
        RetryConfig defaultConfig = RetryConfig.custom()
            .maxAttempts(properties.getRetry().getMaxAttempts())
            .waitDuration(Duration.ofMillis(properties.getRetry().getWaitDurationMs()))
            .build();

        RetryRegistry registry = RetryRegistry.of(defaultConfig);

        // Register custom retry configurations if needed
        for (var entry : properties.getRetry().getCustom().entrySet()) {
            String name = entry.getKey();
            var config = entry.getValue();

            RetryConfig customConfig = RetryConfig.custom()
                .maxAttempts(config.getMaxAttempts())
                .waitDuration(Duration.ofMillis(config.getWaitDurationMs()))
                .build();

            registry.addConfiguration(name, customConfig);
            log.info("Registered custom retry config: {}", name);
        }

        log.info("RetryRegistry initialized - maxAttempts: {}, waitDuration: {}ms",
            properties.getRetry().getMaxAttempts(),
            properties.getRetry().getWaitDurationMs());

        return registry;
    }

    @Bean
    public CircuitBreakerRegistry circuitBreakerRegistry(ResilienceProperties properties) {
        CircuitBreakerConfig defaultConfig = CircuitBreakerConfig.custom()
            .failureRateThreshold(properties.getCircuitBreaker().getFailureRateThreshold())
            .slowCallRateThreshold(properties.getCircuitBreaker().getSlowCallRateThreshold())
            .waitDurationInOpenState(Duration.ofMillis(properties.getCircuitBreaker().getWaitDurationInOpenStateMs()))
            .permittedNumberOfCallsInHalfOpenState(properties.getCircuitBreaker().getPermittedCallsInHalfOpenState())
            .minimumNumberOfCalls(properties.getCircuitBreaker().getMinimumNumberOfCalls())
            .build();

        CircuitBreakerRegistry registry = CircuitBreakerRegistry.of(defaultConfig);

        // Register custom circuit breaker configurations if needed
        for (var entry : properties.getCircuitBreaker().getCustom().entrySet()) {
            String name = entry.getKey();
            var config = entry.getValue();

            CircuitBreakerConfig customConfig = CircuitBreakerConfig.custom()
                .failureRateThreshold(config.getFailureRateThreshold())
                .slowCallRateThreshold(config.getSlowCallRateThreshold())
                .waitDurationInOpenState(Duration.ofMillis(config.getWaitDurationInOpenStateMs()))
                .permittedNumberOfCallsInHalfOpenState(config.getPermittedCallsInHalfOpenState())
                .minimumNumberOfCalls(config.getMinimumNumberOfCalls())
                .build();

            registry.addConfiguration(name, customConfig);
            log.info("Registered custom circuit breaker config: {}", name);
        }

        log.info("CircuitBreakerRegistry initialized - failureRateThreshold: {}%, waitDurationInOpenState: {}ms",
            properties.getCircuitBreaker().getFailureRateThreshold(),
            properties.getCircuitBreaker().getWaitDurationInOpenStateMs());

        return registry;
    }
}