package com.ruleengine.api.controller;

import com.ruleengine.api.dto.*;
import com.ruleengine.domain.model.*;
import com.ruleengine.service.ExecutionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * REST API Controller for Rule Execution
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/execute")
@RequiredArgsConstructor
@Tag(name = "Execution", description = "Rule Execution API")
public class ExecutionController {

    private final ExecutionService executionService;

    @PostMapping
    @Operation(summary = "Execute rules against facts")
    public ResponseEntity<ExecutionResponse> execute(
            @RequestHeader("X-Tenant-Id") String tenantId,
            @Valid @RequestBody ExecutionRequestDto request) {
        
        ExecutionRequest executionRequest = mapToExecutionRequest(request, tenantId);
        ExecutionResult result = executionService.execute(executionRequest);
        
        return ResponseEntity.ok(mapToResponse(result));
    }

    @PostMapping("/simulate")
    @Operation(summary = "Simulate rule execution (dry-run)")
    public ResponseEntity<ExecutionResponse> simulate(
            @RequestHeader("X-Tenant-Id") String tenantId,
            @Valid @RequestBody ExecutionRequestDto request) {
        
        ExecutionRequest executionRequest = mapToExecutionRequest(request, tenantId);
        ExecutionResult result = executionService.simulate(executionRequest);
        
        return ResponseEntity.ok(mapToResponse(result));
    }

    @PostMapping("/bulk-simulate")
    @Operation(summary = "Bulk simulation with multiple fact sets")
    public ResponseEntity<List<ExecutionResponse>> bulkSimulate(
            @RequestHeader("X-Tenant-Id") String tenantId,
            @Valid @RequestBody BulkSimulationRequest request) {
        
        List<Fact> facts = request.getFacts().stream()
            .map(this::mapToFact)
            .toList();
        
        List<ExecutionResult> results = executionService.bulkSimulate(tenantId, facts);
        
        return ResponseEntity.ok(results.stream()
            .map(this::mapToResponse)
            .toList());
    }

    @PostMapping("/what-if")
    @Operation(summary = "What-if analysis with scenario comparison")
    public ResponseEntity<Map<String, ExecutionResponse>> whatIfAnalysis(
            @RequestHeader("X-Tenant-Id") String tenantId,
            @Valid @RequestBody WhatIfRequest request) {
        
        Fact baseFact = mapToFact(request.getBaseFact());
        
        Map<String, ExecutionResult> results = executionService.whatIfAnalysis(
            tenantId, baseFact, request.getScenarios());
        
        return ResponseEntity.ok(results.entrySet().stream()
            .collect(java.util.stream.Collectors.toMap(
                Map.Entry::getKey,
                e -> mapToResponse(e.getValue())
            )));
    }

    @DeleteMapping("/sessions/{sessionId}")
    @Operation(summary = "Clear stateful session")
    public ResponseEntity<Void> clearSession(@PathVariable String sessionId) {
        executionService.clearSession(sessionId);
        return ResponseEntity.noContent().build();
    }

    // Mappers
    private ExecutionRequest mapToExecutionRequest(ExecutionRequestDto dto, String tenantId) {
        return ExecutionRequest.builder()
            .tenantId(tenantId)
            .executionMode(dto.getExecutionMode() != null ? dto.getExecutionMode() : ExecutionMode.STATELESS)
            .fact(mapToFact(dto.getFact()))
            .sessionId(dto.getSessionId())
            .simulation(dto.isSimulation())
            .ruleIds(dto.getRuleIds())
            .tags(dto.getTags())
            .enableTrace(dto.isEnableTrace())
            .maxRulesToTrigger(dto.getMaxRulesToTrigger())
            .correlationId(dto.getCorrelationId())
            .build();
    }

    private Fact mapToFact(FactDto dto) {
        return Fact.builder()
            .factId(dto.getFactId())
            .factType(dto.getFactType())
            .timestamp(dto.getTimestamp() != null ? dto.getTimestamp() : System.currentTimeMillis())
            .attributes(dto.getAttributes())
            .build();
    }

    private ExecutionResponse mapToResponse(ExecutionResult result) {
        return ExecutionResponse.builder()
            .executionId(result.getExecutionId())
            .tenantId(result.getTenantId())
            .timestamp(result.getTimestamp())
            .executionTimeMs(result.getExecutionTimeMs())
            .rulesEvaluated(result.getRulesEvaluated())
            .rulesTriggered(result.getRulesTriggered())
            .triggeredRules(result.getTriggeredRules())
            .actions(result.getActions())
            .trace(result.getTrace())
            .simulation(result.isSimulation())
            .errors(result.getErrors())
            .build();
    }
}
