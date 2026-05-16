package com.example.agent.api.controller;

import com.example.agent.api.dto.ChatRequest;
import com.example.agent.api.dto.ChatResponse;
import com.example.agent.llm.client.LlmClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/stream")
public class StreamingController {

    private static final Logger log = LoggerFactory.getLogger(StreamingController.class);

    private final LlmClient llmClient;

    public StreamingController(LlmClient llmClient) {
        this.llmClient = llmClient;
    }

    @PostMapping(produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public ResponseEntity<StreamingResponseBody> stream(@Valid @RequestBody ChatRequest request) {
        log.info("Received streaming chat request: {}", request.message());

        StreamingResponseBody stream = outputStream -> {
            try {
                String content = llmClient.streamingChat(request);

                // Stream data in SSE format
                String[] tokens = content.split("(?<=\\G.{1})");
                for (String token : tokens) {
                    String sseData = "event: data\ndata: " + escapeSseData(token) + "\n\n";
                    outputStream.write(sseData.getBytes());
                    outputStream.flush();
                    Thread.sleep(10);
                }

                outputStream.write("event: done\ndata: [DONE]\n\n".getBytes());
                outputStream.flush();
            } catch (Exception e) {
                log.error("Error in streaming response", e);
                try {
                    outputStream.write(("data: {\"error\":\"" + e.getMessage() + "\"}\n\n").getBytes());
                    outputStream.flush();
                } catch (Exception ex) {
                    log.error("Failed to send error response", ex);
                }
            }
        };

        return ResponseEntity.ok()
            .header("Cache-Control", "no-cache")
            .header("Connection", "keep-alive")
            .header("X-Accel-Buffering", "no")
            .body(stream);
    }

    private String escapeSseData(String data) {
        if (data == null) return "";
        return data.replace("\\", "\\\\")
            .replace("\n", "\\n")
            .replace("\r", "\\r");
    }
}