package com.ruleengine.api.dto;

import com.ruleengine.domain.model.RuleStatus;
import com.ruleengine.domain.model.RuleType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.Instant;
import java.util.Set;

/**
 * Request DTO for creating a new rule
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateRuleRequest {

    @NotBlank(message = "ruleId is required")
    private String ruleId;

    @NotBlank(message = "name is required")
    private String name;

    private String description;

    @NotNull(message = "priority is required")
    private Integer priority;

    @NotNull(message = "ruleType is required")
    private RuleType ruleType;

    @NotBlank(message = "conditionExpression is required")
    private String conditionExpression;

    @NotBlank(message = "actionExpression is required")
    private String actionExpression;

    private Instant effectiveFrom;
    private Instant effectiveTo;
    private Set<String> tags;
    private String activationGroup;
    private String ruleflowGroup;
}
