package com.example.agent.api.controller;

import java.util.Map;
import org.springframework.boot.availability.AvailabilityChangeEvent;
import org.springframework.boot.availability.LivenessState;
import org.springframework.context.ApplicationContext;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class HealthController {

    private final ApplicationContext context;

    public HealthController(ApplicationContext context) {
        this.context = context;
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health() {
        return ResponseEntity.ok(Map.of(
            "status", "UP",
            "application", Map.of(
                "name", "agentic-ai",
                "version", "0.0.1-SNAPSHOT"
            )
        ));
    }

    @GetMapping("/ready")
    public ResponseEntity<Map<String, Object>> ready() {
        return ResponseEntity.ok(Map.of(
            "ready", true
        ));
    }

    @PostMapping("/live")
    public ResponseEntity<Map<String, String>> liveness() {
        AvailabilityChangeEvent.publish(this.context, LivenessState.CORRECT);
        return ResponseEntity.ok(Map.of("status", "live"));
    }
}