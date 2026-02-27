package com.ruleengine.infrastructure.kafka;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruleengine.api.dto.FactDto;
import com.ruleengine.domain.model.*;
import com.ruleengine.service.ExecutionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Kafka consumer for streaming rule execution.
 * Processes events from external systems in real-time.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class StreamingRuleExecutor {

    private final ExecutionService executionService;
    private final ObjectMapper objectMapper;

    @KafkaListener(
        topics = "${spring.kafka.topics.rule-events:rule-events}",
        groupId = "${spring.kafka.consumer.group-id:rule-engine-group}",
        concurrency = "3"
    )
    public void onEvent(String message) {
        try {
            StreamingEvent event = objectMapper.readValue(message, StreamingEvent.class);
            log.debug("Processing streaming event: {} for tenant: {}", 
                event.getEventId(), event.getTenantId());

            // Create execution request
            ExecutionRequest request = ExecutionRequest.builder()
                .tenantId(event.getTenantId())
                .executionMode(ExecutionMode.STREAMING)
                .fact(mapToFact(event))
                .correlationId(event.getEventId())
                .enableTrace(false)
                .build();

            // Execute rules
            ExecutionResult result = executionService.execute(request);

            log.debug("Streaming execution completed: {} rules triggered", 
                result.getRulesTriggered());

            // Results could be published to another topic for downstream processing

        } catch (Exception e) {
            log.error("Failed to process streaming event: {}", e.getMessage(), e);
        }
    }

    private Fact mapToFact(StreamingEvent event) {
        return Fact.builder()
            .factId(event.getEventId())
            .factType(event.getEventType())
            .tenantId(event.getTenantId())
            .timestamp(event.getTimestamp())
            .attributes(event.getData())
            .build();
    }

    /**
     * Streaming event payload
     */
    @lombok.Data
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class StreamingEvent {
        private String eventId;
        private String eventType;
        private String tenantId;
        private long timestamp;
        private java.util.Map<String, Object> data;
    }
}
