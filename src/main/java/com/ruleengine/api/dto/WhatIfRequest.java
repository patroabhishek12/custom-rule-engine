package com.ruleengine.api.dto;

import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.util.Map;

/**
 * Request DTO for what-if analysis
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WhatIfRequest {

    @NotNull(message = "baseFact is required")
    private FactDto baseFact;

    @NotNull(message = "scenarios are required")
    private Map<String, Map<String, Object>> scenarios;
}
