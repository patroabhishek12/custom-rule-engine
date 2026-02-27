package com.ruleengine.engine.executor;

import com.ruleengine.domain.model.ExecutionResult.ActionResult;
import com.ruleengine.engine.compiler.CompiledRule;
import com.ruleengine.engine.expression.MvelExpressionParser;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiFunction;

/**
 * Action Executor - Executes rule actions based on AST.
 * 
 * Supports:
 * - Built-in functions (applyFee, sendNotification, etc.)
 * - Custom function registration
 * - Expression-based actions
 */
@Slf4j
@Component
public class ActionExecutor {

    private final MvelExpressionParser expressionParser;
    
    // Registry of custom action functions
    private final Map<String, BiFunction<Object[], Map<String, Object>, Object>> actionFunctions = new ConcurrentHashMap<>();

    public ActionExecutor(MvelExpressionParser expressionParser) {
        this.expressionParser = expressionParser;
        registerBuiltInFunctions();
    }

    /**
     * Execute rule action
     */
    public ActionResult execute(CompiledRule rule, Map<String, Object> context) {
        String expression = rule.getActionAst().getOriginalExpression();
        
        try {
            Object result = expressionParser.evaluate(expression, context);
            
            return ActionResult.builder()
                .ruleId(rule.getRuleId())
                .actionType(rule.getActionAst().getActionType().name())
                .actionExpression(expression)
                .executed(true)
                .result(result)
                .build();
                
        } catch (Exception e) {
            log.error("Action execution failed for rule {}: {}", rule.getRuleId(), e.getMessage());
            
            return ActionResult.builder()
                .ruleId(rule.getRuleId())
                .actionType(rule.getActionAst().getActionType().name())
                .actionExpression(expression)
                .executed(false)
                .result("ERROR: " + e.getMessage())
                .build();
        }
    }

    /**
     * Register a custom action function
     */
    public void registerFunction(String name, BiFunction<Object[], Map<String, Object>, Object> function) {
        actionFunctions.put(name, function);
        log.info("Registered action function: {}", name);
    }

    /**
     * Register built-in action functions
     */
    private void registerBuiltInFunctions() {
        // Apply fee/discount
        registerFunction("applyFee", (args, ctx) -> {
            double feePercent = ((Number) args[0]).doubleValue();
            double amount = ((Number) ctx.getOrDefault("amount", 0)).doubleValue();
            double fee = amount * (feePercent / 100);
            ctx.put("appliedFee", fee);
            return fee;
        });

        registerFunction("applyDiscount", (args, ctx) -> {
            double discountPercent = ((Number) args[0]).doubleValue();
            double amount = ((Number) ctx.getOrDefault("amount", 0)).doubleValue();
            double discount = amount * (discountPercent / 100);
            ctx.put("appliedDiscount", discount);
            return discount;
        });

        // Logging actions
        registerFunction("log", (args, ctx) -> {
            log.info("Rule Action Log: {}", args.length > 0 ? args[0] : "");
            return null;
        });

        // Flag setting
        registerFunction("setFlag", (args, ctx) -> {
            if (args.length >= 2) {
                ctx.put((String) args[0], args[1]);
            }
            return null;
        });

        // Risk scoring
        registerFunction("adjustRiskScore", (args, ctx) -> {
            int adjustment = ((Number) args[0]).intValue();
            int currentScore = ((Number) ctx.getOrDefault("riskScore", 0)).intValue();
            int newScore = Math.max(0, Math.min(100, currentScore + adjustment));
            ctx.put("riskScore", newScore);
            return newScore;
        });

        // Notification
        registerFunction("sendNotification", (args, ctx) -> {
            String channel = args.length > 0 ? (String) args[0] : "default";
            String message = args.length > 1 ? (String) args[1] : "";
            log.info("Notification [{}]: {}", channel, message);
            // In production, this would integrate with notification service
            return Map.of("channel", channel, "message", message, "sent", true);
        });

        // Block/Allow actions
        registerFunction("block", (args, ctx) -> {
            String reason = args.length > 0 ? (String) args[0] : "blocked by rule";
            ctx.put("_blocked", true);
            ctx.put("_blockReason", reason);
            return Map.of("blocked", true, "reason", reason);
        });

        registerFunction("allow", (args, ctx) -> {
            ctx.put("_blocked", false);
            return Map.of("allowed", true);
        });
    }

    /**
     * Get all registered function names
     */
    public java.util.Set<String> getRegisteredFunctions() {
        return actionFunctions.keySet();
    }
}
