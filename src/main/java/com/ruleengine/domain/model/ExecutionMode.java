package com.ruleengine.domain.model;

/**
 * Rule execution modes
 */
public enum ExecutionMode {
    /**
     * Per-request execution, no state retained
     */
    STATELESS,
    
    /**
     * Session-based fact memory
     */
    STATEFUL,
    
    /**
     * Kafka event-driven execution
     */
    STREAMING
}
