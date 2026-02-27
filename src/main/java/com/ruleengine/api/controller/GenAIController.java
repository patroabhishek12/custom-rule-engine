package com.ruleengine.api.controller;

import com.ruleengine.domain.model.Rule;
import com.ruleengine.infrastructure.genai.GenAIService;
import com.ruleengine.infrastructure.genai.GenAIService.*;
import com.ruleengine.service.RuleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST API Controller for GenAI-powered rule operations
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/genai")
@RequiredArgsConstructor
@Tag(name = "GenAI", description = "GenAI-powered Rule Operations")
public class GenAIController {

    private final GenAIService genAIService;
    private final RuleService ruleService;

    @PostMapping("/nl-to-dsl")
    @Operation(summary = "Convert natural language to rule DSL")
    public ResponseEntity<NLToDSLResult> convertNLToDSL(
            @RequestHeader("X-Tenant-Id") String tenantId,
            @RequestBody NLToDSLRequest request) {
        
        NLToDSLResult result = genAIService.convertNaturalLanguageToDSL(
            request.getNaturalLanguage(), tenantId);
        
        return ResponseEntity.ok(result);
    }

    @PostMapping("/optimize")
    @Operation(summary = "Analyze rules for optimization opportunities")
    public ResponseEntity<OptimizationResult> analyzeOptimization(
            @RequestHeader("X-Tenant-Id") String tenantId) {
        
        List<Rule> rules = ruleService.getRulesForTenant(tenantId);
        OptimizationResult result = genAIService.analyzeForOptimization(rules);
        
        return ResponseEntity.ok(result);
    }

    @PostMapping("/impact-analysis/{ruleId}")
    @Operation(summary = "Analyze impact of deploying a rule")
    public ResponseEntity<ImpactAnalysisResult> analyzeImpact(
            @RequestHeader("X-Tenant-Id") String tenantId,
            @PathVariable String ruleId) {
        
        Rule rule = ruleService.getRule(ruleId)
            .orElseThrow(() -> new IllegalArgumentException("Rule not found"));
        
        List<Rule> existingRules = ruleService.getRulesForTenant(tenantId);
        ImpactAnalysisResult result = genAIService.analyzeImpact(rule, existingRules);
        
        return ResponseEntity.ok(result);
    }

    @lombok.Data
    public static class NLToDSLRequest {
        private String naturalLanguage;
    }
}
