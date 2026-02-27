package com.ruleengine.api.dto;

import com.ruleengine.domain.model.RuleStatus;
import com.ruleengine.domain.model.RuleType;
import lombok.*;

import java.time.Instant;
import java.util.Set;

/**
 * Response DTO for rule data
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RuleResponse {

    private String id;
    private String ruleId;
    private String tenantId;
    private String name;
    private String description;
    private Integer priority;
    private Integer version;
    private RuleStatus status;
    private RuleType ruleType;
    private String conditionExpression;
    private String actionExpression;
    private Instant effectiveFrom;
    private Instant effectiveTo;
    private Set<String> tags;
    private Instant createdAt;
    private Instant updatedAt;
}
