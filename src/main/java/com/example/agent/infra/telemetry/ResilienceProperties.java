package com.example.agent.infra.telemetry;

import org.springframework.boot.context.properties.ConfigurationProperties;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Configuration properties for resilience patterns (retry, circuit breaker).
 */
@ConfigurationProperties(prefix = "app.resilience")
public class ResilienceProperties {

    private boolean enabled = true;
    private RetryProperties retry = new RetryProperties();
    private CircuitBreakerProperties circuitBreaker = new CircuitBreakerProperties();

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public RetryProperties getRetry() {
        return retry;
    }

    public void setRetry(RetryProperties retry) {
        this.retry = retry;
    }

    public CircuitBreakerProperties getCircuitBreaker() {
        return circuitBreaker;
    }

    public void setCircuitBreaker(CircuitBreakerProperties circuitBreaker) {
        this.circuitBreaker = circuitBreaker;
    }

    public static class RetryProperties {
        private int maxAttempts = 3;
        private long waitDurationMs = 1000;
        private List<String> retryExceptions = new ArrayList<>();
        private Map<String, CustomRetryConfig> custom = new HashMap<>();

        public int getMaxAttempts() {
            return maxAttempts;
        }

        public void setMaxAttempts(int maxAttempts) {
            this.maxAttempts = maxAttempts;
        }

        public long getWaitDurationMs() {
            return waitDurationMs;
        }

        public void setWaitDurationMs(long waitDurationMs) {
            this.waitDurationMs = waitDurationMs;
        }

        public List<String> getRetryExceptions() {
            return retryExceptions;
        }

        public void setRetryExceptions(List<String> retryExceptions) {
            this.retryExceptions = retryExceptions;
        }

        public Map<String, CustomRetryConfig> getCustom() {
            return custom;
        }

        public void setCustom(Map<String, CustomRetryConfig> custom) {
            this.custom = custom;
        }
    }

    public static class CustomRetryConfig {
        private int maxAttempts;
        private long waitDurationMs;
        private List<String> retryExceptions = new ArrayList<>();

        public int getMaxAttempts() {
            return maxAttempts;
        }

        public void setMaxAttempts(int maxAttempts) {
            this.maxAttempts = maxAttempts;
        }

        public long getWaitDurationMs() {
            return waitDurationMs;
        }

        public void setWaitDurationMs(long waitDurationMs) {
            this.waitDurationMs = waitDurationMs;
        }

        public List<String> getRetryExceptions() {
            return retryExceptions;
        }

        public void setRetryExceptions(List<String> retryExceptions) {
            this.retryExceptions = retryExceptions;
        }
    }

    public static class CircuitBreakerProperties {
        private float failureRateThreshold = 50;
        private float slowCallRateThreshold = 100;
        private long slowCallDurationMs = 60000;
        private long waitDurationInOpenStateMs = 60000;
        private int permittedCallsInHalfOpenState = 10;
        private int minimumNumberOfCalls = 10;
        private String slidingWindowType = "COUNT_BASED";
        private Map<String, CustomCircuitBreakerConfig> custom = new HashMap<>();

        public float getFailureRateThreshold() {
            return failureRateThreshold;
        }

        public void setFailureRateThreshold(float failureRateThreshold) {
            this.failureRateThreshold = failureRateThreshold;
        }

        public float getSlowCallRateThreshold() {
            return slowCallRateThreshold;
        }

        public void setSlowCallRateThreshold(float slowCallRateThreshold) {
            this.slowCallRateThreshold = slowCallRateThreshold;
        }

        public long getSlowCallDurationMs() {
            return slowCallDurationMs;
        }

        public void setSlowCallDurationMs(long slowCallDurationMs) {
            this.slowCallDurationMs = slowCallDurationMs;
        }

        public long getWaitDurationInOpenStateMs() {
            return waitDurationInOpenStateMs;
        }

        public void setWaitDurationInOpenStateMs(long waitDurationInOpenStateMs) {
            this.waitDurationInOpenStateMs = waitDurationInOpenStateMs;
        }

        public int getPermittedCallsInHalfOpenState() {
            return permittedCallsInHalfOpenState;
        }

        public void setPermittedCallsInHalfOpenState(int permittedCallsInHalfOpenState) {
            this.permittedCallsInHalfOpenState = permittedCallsInHalfOpenState;
        }

        public int getMinimumNumberOfCalls() {
            return minimumNumberOfCalls;
        }

        public void setMinimumNumberOfCalls(int minimumNumberOfCalls) {
            this.minimumNumberOfCalls = minimumNumberOfCalls;
        }

        public String getSlidingWindowType() {
            return slidingWindowType;
        }

        public void setSlidingWindowType(String slidingWindowType) {
            this.slidingWindowType = slidingWindowType;
        }

        public Map<String, CustomCircuitBreakerConfig> getCustom() {
            return custom;
        }

        public void setCustom(Map<String, CustomCircuitBreakerConfig> custom) {
            this.custom = custom;
        }
    }

    public static class CustomCircuitBreakerConfig {
        private float failureRateThreshold;
        private float slowCallRateThreshold;
        private long slowCallDurationMs;
        private long waitDurationInOpenStateMs;
        private int permittedCallsInHalfOpenState;
        private int minimumNumberOfCalls;
        private String slidingWindowType;

        public float getFailureRateThreshold() {
            return failureRateThreshold;
        }

        public void setFailureRateThreshold(float failureRateThreshold) {
            this.failureRateThreshold = failureRateThreshold;
        }

        public float getSlowCallRateThreshold() {
            return slowCallRateThreshold;
        }

        public void setSlowCallRateThreshold(float slowCallRateThreshold) {
            this.slowCallRateThreshold = slowCallRateThreshold;
        }

        public long getSlowCallDurationMs() {
            return slowCallDurationMs;
        }

        public void setSlowCallDurationMs(long slowCallDurationMs) {
            this.slowCallDurationMs = slowCallDurationMs;
        }

        public long getWaitDurationInOpenStateMs() {
            return waitDurationInOpenStateMs;
        }

        public void setWaitDurationInOpenStateMs(long waitDurationInOpenStateMs) {
            this.waitDurationInOpenStateMs = waitDurationInOpenStateMs;
        }

        public int getPermittedCallsInHalfOpenState() {
            return permittedCallsInHalfOpenState;
        }

        public void setPermittedCallsInHalfOpenState(int permittedCallsInHalfOpenState) {
            this.permittedCallsInHalfOpenState = permittedCallsInHalfOpenState;
        }

        public int getMinimumNumberOfCalls() {
            return minimumNumberOfCalls;
        }

        public void setMinimumNumberOfCalls(int minimumNumberOfCalls) {
            this.minimumNumberOfCalls = minimumNumberOfCalls;
        }

        public String getSlidingWindowType() {
            return slidingWindowType;
        }

        public void setSlidingWindowType(String slidingWindowType) {
            this.slidingWindowType = slidingWindowType;
        }
    }
}