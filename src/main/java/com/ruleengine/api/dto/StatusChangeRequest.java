package com.ruleengine.api.dto;

import com.ruleengine.domain.model.RuleStatus;
import jakarta.validation.constraints.NotNull;
import lombok.*;

/**
 * Request DTO for changing rule status
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StatusChangeRequest {

    @NotNull(message = "status is required")
    private RuleStatus status;
}
