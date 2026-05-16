package com.example.agent.infra.kafka;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;

/**
 * Kafka implementation of workflow event publisher.
 *
 * Publishes events to the agent-workflow-events topic.
 */
@Component
public class KafkaWorkflowEventPublisher implements WorkflowEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(KafkaWorkflowEventPublisher.class);
    private static final String TOPIC = "agent-workflow-events";

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public KafkaWorkflowEventPublisher(KafkaTemplate<String, String> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
    }

    @Override
    public void publish(WorkflowEvent event) {
        try {
            String json = objectMapper.writeValueAsString(event);
            String key = event.conversationId() != null ? event.conversationId() : event.requestId();

            CompletableFuture<SendResult<String, String>> future =
                kafkaTemplate.send(TOPIC, key, json);

            future.whenComplete((result, ex) -> {
                if (ex != null) {
                    log.error("Failed to publish workflow event: {}", event.eventId(), ex);
                } else {
                    log.debug("Published workflow event: {} to partition: {} offset: {}",
                        event.eventId(),
                        result.getRecordMetadata().partition(),
                        result.getRecordMetadata().offset());
                }
            });
        } catch (Exception e) {
            log.error("Failed to serialize workflow event: {}", event.eventId(), e);
            // Don't throw - log and continue to avoid blocking the agent
        }
    }
}