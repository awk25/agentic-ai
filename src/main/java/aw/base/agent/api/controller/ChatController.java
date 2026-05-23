package aw.base.agent.api.controller;

import aw.base.agent.api.dto.ChatRequest;
import aw.base.agent.api.dto.ChatResponse;
import aw.base.agent.llm.client.MinimaxClient;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/chat")
public class ChatController {

    private static final Logger log = LoggerFactory.getLogger(ChatController.class);

    private final MinimaxClient minimaxClient;

    public ChatController(MinimaxClient minimaxClient) {
        this.minimaxClient = minimaxClient;
    }

    @PostMapping
    public ResponseEntity<ChatResponse> chat(@Valid @RequestBody ChatRequest request) {
        log.info("Received chat request: {}", request.message());
        var response = minimaxClient.chat(request);
        return ResponseEntity.ok(response);
    }
}