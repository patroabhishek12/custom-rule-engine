package com.ruleengine.domain.model;

import lombok.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Result of rule execution including triggered rules and actions
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExecutionResult {

    /**
     * Unique execution ID for tracing
     */
    private String executionId;

    /**
     * Tenant ID
     */
    private String tenantId;

    /**
     * Execution timestamp
     */
    private Instant timestamp;

    /**
     * Total execution time in milliseconds
     */
    private long executionTimeMs;

    /**
     * Number of rules evaluated
     */
    private int rulesEvaluated;

    /**
     * Number of rules triggered
     */
    private int rulesTriggered;

    /**
     * List of triggered rule results
     */
    @Builder.Default
    private List<RuleExecutionDetail> triggeredRules = new ArrayList<>();

    /**
     * List of actions to be performed
     */
    @Builder.Default
    private List<ActionResult> actions = new ArrayList<>();

    /**
     * Execution trace for debugging
     */
    @Builder.Default
    private List<TraceEntry> trace = new ArrayList<>();

    /**
     * Whether this was a simulation (dry-run)
     */
    private boolean simulation;

    /**
     * Any errors during execution
     */
    @Builder.Default
    private List<String> errors = new ArrayList<>();

    /**
     * Add a triggered rule detail
     */
    public void addTriggeredRule(RuleExecutionDetail detail) {
        if (triggeredRules == null) {
            triggeredRules = new ArrayList<>();
        }
        triggeredRules.add(detail);
    }

    /**
     * Add an action result
     */
    public void addAction(ActionResult action) {
        if (actions == null) {
            actions = new ArrayList<>();
        }
        actions.add(action);
    }

    /**
     * Add a trace entry
     */
    public void addTrace(TraceEntry entry) {
        if (trace == null) {
            trace = new ArrayList<>();
        }
        trace.add(entry);
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RuleExecutionDetail {
        private String ruleId;
        private String ruleName;
        private int priority;
        private long evaluationTimeNs;
        private boolean triggered;
        private String conditionResult;
        private Map<String, Object> conditionValues;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ActionResult {
        private String ruleId;
        private String actionType;
        private String actionExpression;
        private Map<String, Object> parameters;
        private boolean executed;
        private Object result;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TraceEntry {
        private long timestampNs;
        private String phase;
        private String message;
        private Map<String, Object> data;
    }
}
