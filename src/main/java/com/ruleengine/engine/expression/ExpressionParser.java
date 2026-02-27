package com.ruleengine.engine.expression;

import com.ruleengine.engine.compiler.CompiledRule.ActionNode;
import com.ruleengine.engine.compiler.CompiledRule.ConditionNode;

import java.util.Map;

/**
 * Pluggable expression parser interface.
 * Implementations can use MVEL, SpEL, GraalVM JS, or custom parsers.
 */
public interface ExpressionParser {

    /**
     * Parse a condition expression into an AST
     */
    ConditionNode parseCondition(String expression);

    /**
     * Parse an action expression into an AST
     */
    ActionNode parseAction(String expression);

    /**
     * Validate expression syntax
     */
    void validate(String expression) throws ExpressionValidationException;

    /**
     * Get the expression language name
     */
    String getLanguage();

    class ExpressionValidationException extends RuntimeException {
        public ExpressionValidationException(String message) {
            super(message);
        }
        public ExpressionValidationException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
