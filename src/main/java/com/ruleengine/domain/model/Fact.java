package com.ruleengine.domain.model;

import lombok.*;
import java.util.HashMap;
import java.util.Map;

/**
 * Fact represents the input data against which rules are evaluated.
 * Facts are immutable during rule execution for thread safety.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Fact {

    /**
     * Unique identifier for this fact
     */
    private String factId;

    /**
     * Type of fact (e.g., "transaction", "user", "order")
     */
    private String factType;

    /**
     * Tenant ID for multi-tenant isolation
     */
    private String tenantId;

    /**
     * Timestamp when the fact was created
     */
    private long timestamp;

    /**
     * Fact attributes as key-value pairs
     */
    @Builder.Default
    private Map<String, Object> attributes = new HashMap<>();

    /**
     * Get attribute value by key with type casting
     */
    @SuppressWarnings("unchecked")
    public <T> T getAttribute(String key) {
        return (T) attributes.get(key);
    }

    /**
     * Get attribute value with default
     */
    @SuppressWarnings("unchecked")
    public <T> T getAttribute(String key, T defaultValue) {
        Object value = attributes.get(key);
        return value != null ? (T) value : defaultValue;
    }

    /**
     * Get nested attribute using dot notation (e.g., "user.address.city")
     */
    @SuppressWarnings("unchecked")
    public <T> T getNestedAttribute(String path) {
        String[] parts = path.split("\\.");
        Object current = attributes;
        
        for (String part : parts) {
            if (current instanceof Map) {
                current = ((Map<String, Object>) current).get(part);
            } else {
                return null;
            }
        }
        return (T) current;
    }

    /**
     * Create an immutable copy of this fact
     */
    public Fact toImmutable() {
        return Fact.builder()
            .factId(this.factId)
            .factType(this.factType)
            .tenantId(this.tenantId)
            .timestamp(this.timestamp)
            .attributes(Map.copyOf(this.attributes))
            .build();
    }
}
