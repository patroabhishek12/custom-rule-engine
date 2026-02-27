package com.ruleengine.api.dto;

import com.ruleengine.domain.model.ExecutionResult.*;
import lombok.*;

import java.time.Instant;
import java.util.List;

/**
 * Response DTO for rule execution
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExecutionResponse {

    private String executionId;
    private String tenantId;
    private Instant timestamp;
    private long executionTimeMs;
    private int rulesEvaluated;
    private int rulesTriggered;
    private List<RuleExecutionDetail> triggeredRules;
    private List<ActionResult> actions;
    private List<TraceEntry> trace;
    private boolean simulation;
    private List<String> errors;
}
