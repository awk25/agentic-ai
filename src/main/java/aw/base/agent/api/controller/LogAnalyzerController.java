package aw.base.agent.api.controller;

import aw.base.agent.api.dto.*;
import aw.base.agent.api.service.LogAnalyzerService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.*;
import java.util.List;
import java.util.Map;

/**
 * REST controller for log analysis.
 */
@RestController
@RequestMapping("/api/v1/logs")
public class LogAnalyzerController {

    private static final Logger log = LoggerFactory.getLogger(LogAnalyzerController.class);

    private final LogAnalyzerService analyzerService;

    public LogAnalyzerController(LogAnalyzerService analyzerService) {
        this.analyzerService = analyzerService;
    }

    /**
     * Analyze logs from raw text in request body.
     */
    @PostMapping("/analyze")
    public ResponseEntity<LogAnalysisResponse> analyze(@RequestBody LogAnalysisRequest request) {
        log.info("Analyzing logs: {} chars", request.logs().length());

        var response = analyzerService.analyze(request.logs(), request.question());
        return ResponseEntity.ok(response);
    }

    /**
     * Analyze logs from uploaded file.
     */
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<LogAnalysisResponse> upload(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "question", required = false) String question) {

        log.info("Processing uploaded file: {} ({} bytes)",
            file.getOriginalFilename(), file.getSize());

        try {
            String logs = new String(file.getBytes());
            String q = question != null ? question : "Analyze these logs for issues and problems";

            var response = analyzerService.analyze(logs, q);
            return ResponseEntity.ok(response);
        } catch (IOException e) {
            log.error("Failed to process upload: {}", e.getMessage());
            return ResponseEntity.badRequest()
                .body(new LogAnalysisResponse(
                    null, List.of(), List.of(), "File read error: " + e.getMessage(),
                    List.of(), System.currentTimeMillis(), 0
                ));
        }
    }

    /**
     * Analyze logs from file path on server.
     */
    @PostMapping("/analyze-file")
    public ResponseEntity<LogAnalysisResponse> analyzeFile(
            @RequestParam("path") String filePath,
            @RequestParam(value = "question", required = false) String question) {

        log.info("Analyzing file: {}", filePath);

        String q = question != null ? question : "Analyze these logs for issues and problems";
        var response = analyzerService.analyzeFile(filePath, q);
        return ResponseEntity.ok(response);
    }

    /**
     * Quick health check - returns log format info.
     */
    @GetMapping("/format")
    public ResponseEntity<Map<String, String>> format() {
        return ResponseEntity.ok(Map.of(
            "supported", "Plain text, JSON",
            "timestamp", "ISO-8601 preferred",
            "levels", "ERROR, WARN, INFO, DEBUG, TRACE"
        ));
    }
}