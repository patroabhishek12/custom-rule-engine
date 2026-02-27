package com.ruleengine.api.dto;

import jakarta.validation.constraints.NotEmpty;
import lombok.*;

import java.util.List;

/**
 * Request DTO for bulk simulation
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BulkSimulationRequest {

    @NotEmpty(message = "at least one fact is required")
    private List<FactDto> facts;
}
