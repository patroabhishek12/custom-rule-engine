package com.ruleengine.engine.expression;

import com.ruleengine.engine.compiler.CompiledRule.ActionNode;
import com.ruleengine.engine.compiler.CompiledRule.ConditionNode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.expression.EvaluationContext;
import org.springframework.expression.Expression;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.StandardEvaluationContext;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Spring Expression Language (SpEL) based parser implementation.
 * SpEL provides powerful expression capabilities with Spring integration.
 */
@Slf4j
@Component
public class SpelExpressionParserImpl implements com.ruleengine.engine.expression.ExpressionParser {

    private final ExpressionParser spelParser = new SpelExpressionParser();
    private final Map<String, Expression> expressionCache = new ConcurrentHashMap<>();

    @Override
    public ConditionNode parseCondition(String expression) {
        // Pre-compile for validation
        parseExpression(expression);
        
        return ConditionNode.builder()
            .nodeType(ConditionNode.NodeType.COMPARISON)
            .originalExpression(expression)
            .build();
    }

    @Override
    public ActionNode parseAction(String expression) {
        parseExpression(expression);
        
        return ActionNode.builder()
            .actionType(ActionNode.ActionType.FUNCTION_CALL)
            .originalExpression(expression)
            .build();
    }

    @Override
    public void validate(String expression) throws ExpressionValidationException {
        try {
            spelParser.parseExpression(expression);
        } catch (Exception e) {
            throw new ExpressionValidationException("Invalid SpEL expression: " + e.getMessage(), e);
        }
    }

    @Override
    public String getLanguage() {
        return "SpEL";
    }

    /**
     * Parse and cache expression
     */
    public Expression parseExpression(String expression) {
        return expressionCache.computeIfAbsent(expression, spelParser::parseExpression);
    }

    /**
     * Evaluate expression with context
     */
    public Object evaluate(String expression, Map<String, Object> context) {
        Expression expr = parseExpression(expression);
        EvaluationContext evalContext = createContext(context);
        return expr.getValue(evalContext);
    }

    /**
     * Evaluate condition as boolean
     */
    public boolean evaluateCondition(String expression, Map<String, Object> context) {
        Object result = evaluate(expression, context);
        if (result instanceof Boolean) {
            return (Boolean) result;
        }
        throw new ExpressionValidationException("Condition must evaluate to boolean");
    }

    private EvaluationContext createContext(Map<String, Object> variables) {
        StandardEvaluationContext context = new StandardEvaluationContext();
        variables.forEach(context::setVariable);
        return context;
    }
}
