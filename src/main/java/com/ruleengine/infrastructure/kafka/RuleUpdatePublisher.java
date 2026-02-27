package com.ruleengine.infrastructure.kafka;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruleengine.infrastructure.kafka.RuleUpdateListener.RuleUpdateEvent;
import com.ruleengine.infrastructure.kafka.RuleUpdateListener.RuleUpdateEvent.EventType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

/**
 * Kafka producer for rule update events
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RuleUpdatePublisher {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    @Value("${spring.kafka.topics.rule-updates:rule-updates}")
    private String topic;

    /**
     * Publish rule created event
     */
    public void publishCreated(String ruleId, String tenantId) {
        publish(EventType.CREATED, ruleId, tenantId);
    }

    /**
     * Publish rule updated event
     */
    public void publishUpdated(String ruleId, String tenantId) {
        publish(EventType.UPDATED, ruleId, tenantId);
    }

    /**
     * Publish rule deployed event
     */
    public void publishDeployed(String ruleId, String tenantId) {
        publish(EventType.DEPLOYED, ruleId, tenantId);
    }

    /**
     * Publish rule deleted event
     */
    public void publishDeleted(String ruleId, String tenantId) {
        publish(EventType.DELETED, ruleId, tenantId);
    }

    /**
     * Publish tenant reload event
     */
    public void publishTenantReload(String tenantId) {
        publish(EventType.TENANT_RELOAD, null, tenantId);
    }

    /**
     * Publish full reload event
     */
    public void publishFullReload() {
        publish(EventType.FULL_RELOAD, null, null);
    }

    private void publish(EventType eventType, String ruleId, String tenantId) {
        try {
            RuleUpdateEvent event = new RuleUpdateEvent(
                eventType, ruleId, tenantId, System.currentTimeMillis());
            
            String message = objectMapper.writeValueAsString(event);
            String key = tenantId != null ? tenantId : "global";
            
            kafkaTemplate.send(topic, key, message)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Failed to publish rule update event: {}", ex.getMessage());
                    } else {
                        log.debug("Published rule update event: {}", eventType);
                    }
                });
                
        } catch (JsonProcessingException e) {
            log.error("Failed to serialize rule update event", e);
        }
    }
}
