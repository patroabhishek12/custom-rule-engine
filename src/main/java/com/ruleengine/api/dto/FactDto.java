package com.ruleengine.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.util.Map;

/**
 * DTO for fact data
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FactDto {

    private String factId;

    @NotBlank(message = "factType is required")
    private String factType;

    private Long timestamp;

    @NotNull(message = "attributes are required")
    private Map<String, Object> attributes;
}
