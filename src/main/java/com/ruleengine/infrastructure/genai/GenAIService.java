package com.ruleengine.infrastructure.genai;

import com.ruleengine.domain.model.Rule;
import com.ruleengine.domain.model.ExecutionResult;
import lombok.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;

/**
 * GenAI Service for intelligent rule operations.
 * 
 * Features:
 * - Natural Language to DSL conversion
 * - Rule optimization suggestions
 * - Execution explainability
 * - Impact analysis
 * - Auto rule suggestions
 */
@Slf4j
@Service
public class GenAIService {

    @Value("${genai.api.url:https://api.openai.com/v1}")
    private String apiUrl;

    @Value("${genai.api.key:}")
    private String apiKey;

    @Value("${genai.model:gpt-4}")
    private String model;

    private final RestTemplate restTemplate = new RestTemplate();

    /**
     * Convert natural language to rule DSL
     */
    public NLToDSLResult convertNaturalLanguageToDSL(String naturalLanguage, String tenantId) {
        log.info("Converting NL to DSL: {}", naturalLanguage);
        
        String prompt = buildNLToDSLPrompt(naturalLanguage);
        
        // TODO: Integrate with actual LLM API
        // For now, return a placeholder result
        return NLToDSLResult.builder()
            .originalText(naturalLanguage)
            .conditionExpression("/* Generated condition */")
            .actionExpression("/* Generated action */")
            .confidence(0.85)
            .suggestions(List.of("Consider adding null checks", "Verify business logic"))
            .build();
    }

    /**
     * Analyze rules for optimization opportunities
     */
    public OptimizationResult analyzeForOptimization(List<Rule> rules) {
        log.info("Analyzing {} rules for optimization", rules.size());
        
        // TODO: Implement actual LLM-based analysis
        return OptimizationResult.builder()
            .redundantRules(List.of())
            .overlappingConditions(List.of())
            .mergeOpportunities(List.of())
            .simplificationSuggestions(List.of())
            .build();
    }

    /**
     * Generate human-readable explanation for execution result
     */
    public String explainExecution(ExecutionResult result, Map<String, Object> factData) {
        log.debug("Generating execution explanation for: {}", result.getExecutionId());
        
        StringBuilder explanation = new StringBuilder();
        explanation.append("## Execution Summary\n\n");
        explanation.append(String.format("- **Rules Evaluated**: %d\n", result.getRulesEvaluated()));
        explanation.append(String.format("- **Rules Triggered**: %d\n", result.getRulesTriggered()));
        explanation.append(String.format("- **Execution Time**: %dms\n\n", result.getExecutionTimeMs()));

        if (!result.getTriggeredRules().isEmpty()) {
            explanation.append("### Triggered Rules\n\n");
            for (var triggered : result.getTriggeredRules()) {
                explanation.append(String.format("- **%s** (Priority: %d)\n", 
                    triggered.getRuleName(), triggered.getPriority()));
            }
        }

        if (!result.getActions().isEmpty()) {
            explanation.append("\n### Actions Performed\n\n");
            for (var action : result.getActions()) {
                explanation.append(String.format("- %s: %s\n", 
                    action.getActionType(), action.getActionExpression()));
            }
        }

        return explanation.toString();
    }

    /**
     * Analyze impact of deploying a rule
     */
    public ImpactAnalysisResult analyzeImpact(Rule rule, List<Rule> existingRules) {
        log.info("Analyzing impact for rule: {}", rule.getRuleId());
        
        // TODO: Implement actual impact analysis with LLM
        return ImpactAnalysisResult.builder()
            .potentialConflicts(List.of())
            .affectedRules(List.of())
            .estimatedImpactPercentage(0.0)
            .riskLevel("LOW")
            .recommendations(List.of("Rule appears safe to deploy"))
            .build();
    }

    /**
     * Suggest new rules based on historical data
     */
    public List<RuleSuggestion> suggestRules(String tenantId, List<Map<String, Object>> historicalData) {
        log.info("Generating rule suggestions for tenant: {}", tenantId);
        
        // TODO: Implement actual pattern mining with LLM
        return List.of();
    }

    private String buildNLToDSLPrompt(String naturalLanguage) {
        return String.format("""
            Convert the following natural language business rule to a rule DSL format:
            
            Input: %s
            
            Output format:
            {
              "condition": "<MVEL expression>",
              "action": "<action function call>"
            }
            
            Guidelines:
            - Use MVEL syntax for conditions
            - Available fact variables: txn.*, user.*, order.*
            - Available actions: applyFee(), applyDiscount(), sendNotification(), block(), allow()
            """, naturalLanguage);
    }

    // Result DTOs
    @Data
    @Builder
    public static class NLToDSLResult {
        private String originalText;
        private String conditionExpression;
        private String actionExpression;
        private double confidence;
        private List<String> suggestions;
    }

    @Data
    @Builder
    public static class OptimizationResult {
        private List<String> redundantRules;
        private List<String> overlappingConditions;
        private List<String> mergeOpportunities;
        private List<String> simplificationSuggestions;
    }

    @Data
    @Builder
    public static class ImpactAnalysisResult {
        private List<String> potentialConflicts;
        private List<String> affectedRules;
        private double estimatedImpactPercentage;
        private String riskLevel;
        private List<String> recommendations;
    }

    @Data
    @Builder
    public static class RuleSuggestion {
        private String suggestedCondition;
        private String suggestedAction;
        private String rationale;
        private double confidence;
    }
}
