package com.ruleengine.engine.trace;

import com.ruleengine.domain.model.ExecutionResult.RuleExecutionDetail;
import com.ruleengine.domain.model.ExecutionResult.TraceEntry;
import com.ruleengine.engine.compiler.CompiledRule;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * Trace Generator for rule execution observability.
 * 
 * Provides:
 * - Execution timeline
 * - Condition evaluation breakdown
 * - Why-triggered explanation
 * - Why-not-triggered explanation
 */
@Component
public class TraceGenerator {

    /**
     * Create trace entry for rule evaluation
     */
    public TraceEntry createTraceEntry(
            CompiledRule rule,
            RuleExecutionDetail detail,
            Map<String, Object> context) {
        
        Map<String, Object> data = new HashMap<>();
        data.put("ruleId", rule.getRuleId());
        data.put("ruleName", rule.getRuleName());
        data.put("priority", rule.getPriority());
        data.put("triggered", detail.isTriggered());
        data.put("conditionResult", detail.getConditionResult());
        data.put("evaluationTimeNs", detail.getEvaluationTimeNs());
        
        if (detail.getConditionValues() != null) {
            data.put("conditionValues", detail.getConditionValues());
        }

        String phase = detail.isTriggered() ? "RULE_TRIGGERED" : "RULE_EVALUATED";
        String message = generateMessage(rule, detail);

        return TraceEntry.builder()
            .timestampNs(System.nanoTime())
            .phase(phase)
            .message(message)
            .data(data)
            .build();
    }

    /**
     * Generate explanation message
     */
    private String generateMessage(CompiledRule rule, RuleExecutionDetail detail) {
        if (detail.isTriggered()) {
            return String.format("Rule '%s' triggered: condition [%s] evaluated to TRUE",
                rule.getRuleName(),
                rule.getConditionAst().getOriginalExpression());
        } else {
            return String.format("Rule '%s' not triggered: condition [%s] evaluated to %s",
                rule.getRuleName(),
                rule.getConditionAst().getOriginalExpression(),
                detail.getConditionResult());
        }
    }

    /**
     * Generate human-readable why-triggered explanation
     */
    public String generateWhyTriggered(
            CompiledRule rule,
            RuleExecutionDetail detail,
            Map<String, Object> context) {
        
        StringBuilder explanation = new StringBuilder();
        explanation.append("Rule '").append(rule.getRuleName()).append("' was triggered because:\n");
        explanation.append("- Condition: ").append(rule.getConditionAst().getOriginalExpression()).append("\n");
        explanation.append("- Result: TRUE\n");
        
        // Add relevant context values
        if (rule.getRequiredVariables() != null) {
            explanation.append("- Evaluated values:\n");
            for (String var : rule.getRequiredVariables()) {
                Object value = getNestedValue(context, var);
                explanation.append("  - ").append(var).append(" = ").append(value).append("\n");
            }
        }
        
        explanation.append("- Action executed: ").append(rule.getActionAst().getOriginalExpression());
        
        return explanation.toString();
    }

    /**
     * Generate human-readable why-not-triggered explanation
     */
    public String generateWhyNotTriggered(
            CompiledRule rule,
            RuleExecutionDetail detail,
            Map<String, Object> context) {
        
        StringBuilder explanation = new StringBuilder();
        explanation.append("Rule '").append(rule.getRuleName()).append("' was NOT triggered because:\n");
        explanation.append("- Condition: ").append(rule.getConditionAst().getOriginalExpression()).append("\n");
        explanation.append("- Result: ").append(detail.getConditionResult()).append("\n");
        
        // Add relevant context values
        if (rule.getRequiredVariables() != null) {
            explanation.append("- Evaluated values:\n");
            for (String var : rule.getRequiredVariables()) {
                Object value = getNestedValue(context, var);
                explanation.append("  - ").append(var).append(" = ").append(value).append("\n");
            }
        }
        
        return explanation.toString();
    }

    /**
     * Get nested value from context
     */
    @SuppressWarnings("unchecked")
    private Object getNestedValue(Map<String, Object> context, String path) {
        String[] parts = path.split("\\.");
        Object current = context;
        
        for (String part : parts) {
            if (current instanceof Map) {
                current = ((Map<String, Object>) current).get(part);
            } else {
                return null;
            }
        }
        
        return current;
    }
}
