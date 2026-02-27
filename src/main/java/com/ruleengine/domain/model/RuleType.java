package com.ruleengine.domain.model;

/**
 * Types of rules supported by the engine
 */
public enum RuleType {
    /**
     * Simple condition-action rule
     */
    SIMPLE,
    
    /**
     * Rule involving multiple fact types
     */
    CROSS_FACT,
    
    /**
     * Rule with aggregation functions (sum, avg, count, etc.)
     */
    AGGREGATION,
    
    /**
     * Time-window based rule (e.g., "3 events within 5 minutes")
     */
    TEMPORAL,
    
    /**
     * Rule that can trigger other rules
     */
    CASCADING,
    
    /**
     * Decision table based rule
     */
    DECISION_TABLE
}
