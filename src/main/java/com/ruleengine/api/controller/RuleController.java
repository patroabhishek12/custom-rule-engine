package com.ruleengine.api.controller;

import com.ruleengine.api.dto.*;
import com.ruleengine.domain.model.Rule;
import com.ruleengine.domain.model.RuleStatus;
import com.ruleengine.engine.compiler.RuleCompiler.ValidationResult;
import com.ruleengine.service.RuleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST API Controller for Rule Management
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/rules")
@RequiredArgsConstructor
@Tag(name = "Rules", description = "Rule Management API")
public class RuleController {

    private final RuleService ruleService;

    @PostMapping
    @Operation(summary = "Create a new rule")
    public ResponseEntity<RuleResponse> createRule(
            @RequestHeader("X-Tenant-Id") String tenantId,
            @RequestHeader(value = "X-User-Id", defaultValue = "system") String userId,
            @Valid @RequestBody CreateRuleRequest request) {
        
        Rule rule = mapToRule(request, tenantId);
        Rule created = ruleService.createRule(rule, userId);
        
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(mapToResponse(created));
    }

    @GetMapping("/{ruleId}")
    @Operation(summary = "Get rule by ID")
    public ResponseEntity<RuleResponse> getRule(
            @PathVariable String ruleId) {
        
        return ruleService.getRule(ruleId)
            .map(rule -> ResponseEntity.ok(mapToResponse(rule)))
            .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping
    @Operation(summary = "Get all rules for tenant")
    public ResponseEntity<List<RuleResponse>> getRules(
            @RequestHeader("X-Tenant-Id") String tenantId,
            @RequestParam(required = false) RuleStatus status) {
        
        List<Rule> rules = status != null 
            ? ruleService.getRulesByStatus(tenantId, status)
            : ruleService.getRulesForTenant(tenantId);
        
        return ResponseEntity.ok(rules.stream()
            .map(this::mapToResponse)
            .toList());
    }

    @PutMapping("/{ruleId}")
    @Operation(summary = "Update a rule")
    public ResponseEntity<RuleResponse> updateRule(
            @PathVariable String ruleId,
            @RequestHeader(value = "X-User-Id", defaultValue = "system") String userId,
            @Valid @RequestBody UpdateRuleRequest request) {
        
        Rule updates = mapToRule(request);
        Rule updated = ruleService.updateRule(ruleId, updates, userId);
        
        return ResponseEntity.ok(mapToResponse(updated));
    }

    @PostMapping("/{ruleId}/deploy")
    @Operation(summary = "Deploy a rule")
    public ResponseEntity<RuleResponse> deployRule(
            @PathVariable String ruleId,
            @RequestHeader(value = "X-User-Id", defaultValue = "system") String userId) {
        
        Rule deployed = ruleService.deployRule(ruleId, userId);
        return ResponseEntity.ok(mapToResponse(deployed));
    }

    @PostMapping("/{ruleId}/status")
    @Operation(summary = "Change rule status")
    public ResponseEntity<RuleResponse> changeStatus(
            @PathVariable String ruleId,
            @RequestHeader(value = "X-User-Id", defaultValue = "system") String userId,
            @RequestBody StatusChangeRequest request) {
        
        Rule updated = ruleService.changeStatus(ruleId, request.getStatus(), userId);
        return ResponseEntity.ok(mapToResponse(updated));
    }

    @PostMapping("/{ruleId}/rollback")
    @Operation(summary = "Rollback rule to previous version")
    public ResponseEntity<RuleResponse> rollbackRule(
            @PathVariable String ruleId,
            @RequestHeader(value = "X-User-Id", defaultValue = "system") String userId,
            @RequestParam int targetVersion) {
        
        Rule rolledBack = ruleService.rollbackRule(ruleId, targetVersion, userId);
        return ResponseEntity.ok(mapToResponse(rolledBack));
    }

    @DeleteMapping("/{ruleId}")
    @Operation(summary = "Delete a rule")
    public ResponseEntity<Void> deleteRule(
            @PathVariable String ruleId,
            @RequestHeader(value = "X-User-Id", defaultValue = "system") String userId) {
        
        ruleService.deleteRule(ruleId, userId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/validate")
    @Operation(summary = "Validate rule syntax")
    public ResponseEntity<ValidationResult> validateRule(
            @RequestHeader("X-Tenant-Id") String tenantId,
            @Valid @RequestBody CreateRuleRequest request) {
        
        Rule rule = mapToRule(request, tenantId);
        ValidationResult result = ruleService.validateRule(rule);
        
        return ResponseEntity.ok(result);
    }

    @GetMapping("/{ruleId}/versions")
    @Operation(summary = "Get all versions of a rule")
    public ResponseEntity<List<RuleResponse>> getRuleVersions(
            @PathVariable String ruleId) {
        
        List<Rule> versions = ruleService.getRuleVersions(ruleId);
        return ResponseEntity.ok(versions.stream()
            .map(this::mapToResponse)
            .toList());
    }

    // Mappers
    private Rule mapToRule(CreateRuleRequest request, String tenantId) {
        return Rule.builder()
            .ruleId(request.getRuleId())
            .tenantId(tenantId)
            .name(request.getName())
            .description(request.getDescription())
            .priority(request.getPriority())
            .ruleType(request.getRuleType())
            .conditionExpression(request.getConditionExpression())
            .actionExpression(request.getActionExpression())
            .effectiveFrom(request.getEffectiveFrom())
            .effectiveTo(request.getEffectiveTo())
            .tags(request.getTags())
            .activationGroup(request.getActivationGroup())
            .ruleflowGroup(request.getRuleflowGroup())
            .build();
    }

    private Rule mapToRule(UpdateRuleRequest request) {
        return Rule.builder()
            .name(request.getName())
            .description(request.getDescription())
            .priority(request.getPriority())
            .conditionExpression(request.getConditionExpression())
            .actionExpression(request.getActionExpression())
            .effectiveFrom(request.getEffectiveFrom())
            .effectiveTo(request.getEffectiveTo())
            .tags(request.getTags())
            .activationGroup(request.getActivationGroup())
            .ruleflowGroup(request.getRuleflowGroup())
            .build();
    }

    private RuleResponse mapToResponse(Rule rule) {
        return RuleResponse.builder()
            .id(rule.getId())
            .ruleId(rule.getRuleId())
            .tenantId(rule.getTenantId())
            .name(rule.getName())
            .description(rule.getDescription())
            .priority(rule.getPriority())
            .version(rule.getVersion())
            .status(rule.getStatus())
            .ruleType(rule.getRuleType())
            .conditionExpression(rule.getConditionExpression())
            .actionExpression(rule.getActionExpression())
            .effectiveFrom(rule.getEffectiveFrom())
            .effectiveTo(rule.getEffectiveTo())
            .tags(rule.getTags())
            .createdAt(rule.getCreatedAt())
            .updatedAt(rule.getUpdatedAt())
            .build();
    }
}
