package com.ruleengine.domain.model;

import lombok.*;
import java.util.Map;

/**
 * Request to execute rules against provided facts
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExecutionRequest {

    /**
     * Tenant ID for multi-tenant isolation
     */
    private String tenantId;

    /**
     * Execution mode (STATELESS, STATEFUL, STREAMING)
     */
    @Builder.Default
    private ExecutionMode executionMode = ExecutionMode.STATELESS;

    /**
     * Primary fact to evaluate
     */
    private Fact fact;

    /**
     * Additional context facts (for cross-fact rules)
     */
    private Map<String, Fact> contextFacts;

    /**
     * Session ID for stateful execution
     */
    private String sessionId;

    /**
     * Whether to run as simulation (dry-run)
     */
    private boolean simulation;

    /**
     * Specific rule IDs to evaluate (null = all applicable rules)
     */
    private java.util.Set<String> ruleIds;

    /**
     * Tags to filter rules
     */
    private java.util.Set<String> tags;

    /**
     * Enable detailed tracing
     */
    @Builder.Default
    private boolean enableTrace = false;

    /**
     * Maximum rules to trigger (0 = unlimited)
     */
    private int maxRulesToTrigger;

    /**
     * Correlation ID for distributed tracing
     */
    private String correlationId;
}
