package com.ruleengine.engine.compiler;

import com.ruleengine.domain.model.Rule;
import com.ruleengine.engine.compiler.CompiledRule.ActionNode;
import com.ruleengine.engine.compiler.CompiledRule.ConditionNode;
import com.ruleengine.engine.expression.ExpressionParser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Rule Compiler - Transforms DSL rules into executable AST representations.
 * 
 * Supports:
 * - JSON DSL parsing
 * - Expression validation
 * - Variable extraction
 * - Hot reload compilation
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RuleCompiler {

    private final ExpressionParser expressionParser;

    // Pattern to extract variables from expressions (e.g., txn.amount, user.segment)
    private static final Pattern VARIABLE_PATTERN = Pattern.compile("([a-zA-Z_][a-zA-Z0-9_]*(?:\\.[a-zA-Z_][a-zA-Z0-9_]*)*)");

    /**
     * Compile a rule into an executable form
     */
    public CompiledRule compile(Rule rule) {
        log.debug("Compiling rule: {} (version: {})", rule.getRuleId(), rule.getVersion());
        
        try {
            // Parse condition expression to AST
            ConditionNode conditionAst = parseCondition(rule.getConditionExpression());
            
            // Parse action expression to AST
            ActionNode actionAst = parseAction(rule.getActionExpression());
            
            // Extract required variables for optimization
            List<String> requiredVariables = extractVariables(rule.getConditionExpression());
            
            CompiledRule compiled = CompiledRule.from(rule, conditionAst, actionAst);
            compiled.setRequiredVariables(requiredVariables);
            
            log.debug("Successfully compiled rule: {}", rule.getRuleId());
            return compiled;
            
        } catch (Exception e) {
            log.error("Failed to compile rule: {}", rule.getRuleId(), e);
            throw new RuleCompilationException("Failed to compile rule: " + rule.getRuleId(), e);
        }
    }

    /**
     * Validate rule syntax without full compilation
     */
    public ValidationResult validate(Rule rule) {
        List<String> errors = new ArrayList<>();
        List<String> warnings = new ArrayList<>();

        // Validate condition expression
        try {
            expressionParser.validate(rule.getConditionExpression());
        } catch (Exception e) {
            errors.add("Invalid condition expression: " + e.getMessage());
        }

        // Validate action expression
        try {
            expressionParser.validate(rule.getActionExpression());
        } catch (Exception e) {
            errors.add("Invalid action expression: " + e.getMessage());
        }

        // Check for common issues
        if (rule.getPriority() == null || rule.getPriority() < 0) {
            warnings.add("Priority should be a non-negative integer");
        }

        if (rule.getEffectiveFrom() != null && rule.getEffectiveTo() != null 
            && rule.getEffectiveFrom().isAfter(rule.getEffectiveTo())) {
            errors.add("effectiveFrom must be before effectiveTo");
        }

        return ValidationResult.builder()
            .valid(errors.isEmpty())
            .errors(errors)
            .warnings(warnings)
            .build();
    }

    /**
     * Parse condition expression into AST
     */
    private ConditionNode parseCondition(String expression) {
        // Delegate to expression parser for actual parsing
        return expressionParser.parseCondition(expression);
    }

    /**
     * Parse action expression into AST
     */
    private ActionNode parseAction(String expression) {
        return expressionParser.parseAction(expression);
    }

    /**
     * Extract variable names from expression for optimization
     */
    private List<String> extractVariables(String expression) {
        List<String> variables = new ArrayList<>();
        Matcher matcher = VARIABLE_PATTERN.matcher(expression);
        
        while (matcher.find()) {
            String variable = matcher.group(1);
            // Filter out keywords and literals
            if (!isKeyword(variable) && !variables.contains(variable)) {
                variables.add(variable);
            }
        }
        
        return variables;
    }

    private boolean isKeyword(String word) {
        return switch (word.toLowerCase()) {
            case "true", "false", "null", "and", "or", "not", "if", "then", "else" -> true;
            default -> false;
        };
    }

    @lombok.Data
    @lombok.Builder
    public static class ValidationResult {
        private boolean valid;
        private List<String> errors;
        private List<String> warnings;
    }

    public static class RuleCompilationException extends RuntimeException {
        public RuleCompilationException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
