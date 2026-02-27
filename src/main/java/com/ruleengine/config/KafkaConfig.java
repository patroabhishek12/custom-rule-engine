package com.ruleengine.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

/**
 * Kafka configuration for rule update events
 */
@Configuration
public class KafkaConfig {

    @Value("${spring.kafka.topics.rule-updates:rule-updates}")
    private String ruleUpdatesTopic;

    @Value("${spring.kafka.topics.rule-events:rule-events}")
    private String ruleEventsTopic;

    @Bean
    public NewTopic ruleUpdatesTopic() {
        return TopicBuilder.name(ruleUpdatesTopic)
            .partitions(6)
            .replicas(3)
            .compact()
            .build();
    }

    @Bean
    public NewTopic ruleEventsTopic() {
        return TopicBuilder.name(ruleEventsTopic)
            .partitions(12)
            .replicas(3)
            .build();
    }
}
