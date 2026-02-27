package com.ruleengine.engine.expression;

import com.ruleengine.engine.compiler.CompiledRule.ActionNode;
import com.ruleengine.engine.compiler.CompiledRule.ConditionNode;
import lombok.extern.slf4j.Slf4j;
import org.mvel2.MVEL;
import org.mvel2.ParserContext;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * MVEL-based expression parser implementation.
 * MVEL provides fast, type-safe expression evaluation.
 */
@Slf4j
@Component
@Primary
public class MvelExpressionParser implements ExpressionParser {

    private final ParserContext parserContext;
    private final Map<String, Serializable> compiledExpressions = new ConcurrentHashMap<>();

    public MvelExpressionParser() {
        this.parserContext = new ParserContext();
        // Add common imports
        parserContext.addImport(Math.class);
        parserContext.addImport(String.class);
        parserContext.addImport(List.class);
        parserContext.addImport(Map.class);
    }

    @Override
    public ConditionNode parseCondition(String expression) {
        // Pre-compile expression for validation
        compileExpression(expression);
        
        return ConditionNode.builder()
            .nodeType(ConditionNode.NodeType.COMPARISON)
            .originalExpression(expression)
            .build();
    }

    @Override
    public ActionNode parseAction(String expression) {
        // Parse action expressions (can be multiple statements separated by ;)
        String[] statements = expression.split(";");
        
        if (statements.length == 1) {
            return parseSingleAction(expression.trim());
        }
        
        // Multiple actions - create sequence
        List<ActionNode> children = new ArrayList<>();
        for (String stmt : statements) {
            if (!stmt.trim().isEmpty()) {
                children.add(parseSingleAction(stmt.trim()));
            }
        }
        
        return ActionNode.builder()
            .actionType(ActionNode.ActionType.SEQUENCE)
            .children(children)
            .originalExpression(expression)
            .build();
    }

    private ActionNode parseSingleAction(String expression) {
        compileExpression(expression);
        
        // Detect action type
        ActionNode.ActionType actionType;
        String functionName = null;
        
        if (expression.contains("(")) {
            actionType = ActionNode.ActionType.FUNCTION_CALL;
            functionName = expression.substring(0, expression.indexOf("(")).trim();
        } else if (expression.contains("=")) {
            actionType = ActionNode.ActionType.ASSIGNMENT;
        } else {
            actionType = ActionNode.ActionType.FUNCTION_CALL;
            functionName = expression;
        }
        
        return ActionNode.builder()
            .actionType(actionType)
            .functionName(functionName)
            .originalExpression(expression)
            .build();
    }

    @Override
    public void validate(String expression) throws ExpressionValidationException {
        try {
            MVEL.compileExpression(expression, parserContext);
        } catch (Exception e) {
            throw new ExpressionValidationException("Invalid MVEL expression: " + e.getMessage(), e);
        }
    }

    @Override
    public String getLanguage() {
        return "MVEL";
    }

    /**
     * Compile and cache expression
     */
    public Serializable compileExpression(String expression) {
        return compiledExpressions.computeIfAbsent(expression, expr -> {
            try {
                return MVEL.compileExpression(expr, parserContext);
            } catch (Exception e) {
                throw new ExpressionValidationException("Failed to compile expression: " + expr, e);
            }
        });
    }

    /**
     * Evaluate a compiled expression
     */
    public Object evaluate(String expression, Map<String, Object> context) {
        Serializable compiled = compileExpression(expression);
        return MVEL.executeExpression(compiled, context);
    }

    /**
     * Evaluate condition and return boolean
     */
    public boolean evaluateCondition(String expression, Map<String, Object> context) {
        Object result = evaluate(expression, context);
        if (result instanceof Boolean) {
            return (Boolean) result;
        }
        throw new ExpressionValidationException("Condition must evaluate to boolean, got: " + 
            (result != null ? result.getClass().getName() : "null"));
    }
}
