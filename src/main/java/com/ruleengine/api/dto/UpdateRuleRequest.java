package com.ruleengine.api.dto;

import lombok.*;

import java.time.Instant;
import java.util.Set;

/**
 * Request DTO for updating a rule
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateRuleRequest {

    private String name;
    private String description;
    private Integer priority;
    private String conditionExpression;
    private String actionExpression;
    private Instant effectiveFrom;
    private Instant effectiveTo;
    private Set<String> tags;
    private String activationGroup;
    private String ruleflowGroup;
}
