package com.example.agent.infra.telemetry;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration properties for telemetry and observability.
 */
@ConfigurationProperties(prefix = "app.telemetry")
public class TelemetryProperties {

    private boolean enabled = true;
    private String serviceVersion = "0.0.1-SNAPSHOT";
    private String environment = "development";
    private Export export = new Export();

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getServiceVersion() {
        return serviceVersion;
    }

    public void setServiceVersion(String serviceVersion) {
        this.serviceVersion = serviceVersion;
    }

    public String getEnvironment() {
        return environment;
    }

    public void setEnvironment(String environment) {
        this.environment = environment;
    }

    public Export getExport() {
        return export;
    }

    public void setExport(Export export) {
        this.export = export;
    }

    public static class Export {
        private OtelExport otel = new OtelExport();
        private LoggingExport logging = new LoggingExport();

        public OtelExport getOtel() {
            return otel;
        }

        public void setOtel(OtelExport otel) {
            this.otel = otel;
        }

        public LoggingExport getLogging() {
            return logging;
        }

        public void setLogging(LoggingExport logging) {
            this.logging = logging;
        }
    }

    public static class OtelExport {
        private boolean enabled = true;
        private String endpoint = "http://localhost:4317";

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public String getEndpoint() {
            return endpoint;
        }

        public void setEndpoint(String endpoint) {
            this.endpoint = endpoint;
        }
    }

    public static class LoggingExport {
        private boolean enabled = false;

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }
    }
}