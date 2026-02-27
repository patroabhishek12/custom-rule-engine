package com.ruleengine.infrastructure.kafka;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruleengine.domain.model.Rule;
import com.ruleengine.engine.cache.RuleCache;
import com.ruleengine.repository.RuleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Kafka consumer for rule update events.
 * Handles cache invalidation and hot-reload of rules.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RuleUpdateListener {

    private final RuleCache ruleCache;
    private final RuleRepository ruleRepository;
    private final ObjectMapper objectMapper;

    @KafkaListener(
        topics = "${spring.kafka.topics.rule-updates:rule-updates}",
        groupId = "${spring.kafka.consumer.group-id:rule-engine-group}"
    )
    public void onRuleUpdate(String message) {
        try {
            RuleUpdateEvent event = objectMapper.readValue(message, RuleUpdateEvent.class);
            log.info("Received rule update event: {} for rule: {}", event.getEventType(), event.getRuleId());

            switch (event.getEventType()) {
                case CREATED, UPDATED, DEPLOYED -> {
                    ruleRepository.findByRuleId(event.getRuleId())
                        .ifPresent(ruleCache::putRule);
                }
                case DELETED, ARCHIVED -> {
                    ruleCache.removeRule(event.getRuleId(), event.getTenantId());
                }
                case TENANT_RELOAD -> {
                    ruleCache.reloadTenant(event.getTenantId());
                }
                case FULL_RELOAD -> {
                    ruleCache.loadAllActiveRules();
                }
            }
        } catch (Exception e) {
            log.error("Failed to process rule update event: {}", e.getMessage(), e);
        }
    }

    /**
     * Rule update event payload
     */
    @lombok.Data
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class RuleUpdateEvent {
        private EventType eventType;
        private String ruleId;
        private String tenantId;
        private long timestamp;

        public enum EventType {
            CREATED,
            UPDATED,
            DELETED,
            DEPLOYED,
            ARCHIVED,
            TENANT_RELOAD,
            FULL_RELOAD
        }
    }
}
