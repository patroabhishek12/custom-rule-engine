package com.ruleengine.api.dto;

import com.ruleengine.domain.model.ExecutionMode;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.util.Set;

/**
 * Request DTO for rule execution
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExecutionRequestDto {

    private ExecutionMode executionMode;

    @NotNull(message = "fact is required")
    private FactDto fact;

    private String sessionId;
    private boolean simulation;
    private Set<String> ruleIds;
    private Set<String> tags;
    private boolean enableTrace;
    private int maxRulesToTrigger;
    private String correlationId;
}
