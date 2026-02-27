package com.ruleengine.engine.compiler;

import com.ruleengine.domain.model.Rule;
import com.ruleengine.domain.model.RuleType;
import lombok.*;
import java.io.Serializable;
import java.util.List;

/**
 * Compiled rule representation with pre-parsed AST for fast execution.
 * Compiled rules are cached in memory for optimal performance.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CompiledRule implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * Original rule ID
     */
    private String ruleId;

    /**
     * Rule name for tracing
     */
    private String ruleName;

    /**
     * Tenant ID
     */
    private String tenantId;

    /**
     * Rule priority (higher = more important)
     */
    private int priority;

    /**
     * Rule version
     */
    private int version;

    /**
     * Rule type
     */
    private RuleType ruleType;

    /**
     * Parsed condition AST
     */
    private ConditionNode conditionAst;

    /**
     * Parsed action AST
     */
    private ActionNode actionAst;

    /**
     * Activation group (only one rule in group can fire)
     */
    private String activationGroup;

    /**
     * Ruleflow group for sequencing
     */
    private String ruleflowGroup;

    /**
     * Variables extracted from condition (for optimization)
     */
    private List<String> requiredVariables;

    /**
     * Compilation timestamp
     */
    private long compiledAt;

    /**
     * Create compiled rule from domain rule
     */
    public static CompiledRule from(Rule rule, ConditionNode condition, ActionNode action) {
        return CompiledRule.builder()
            .ruleId(rule.getRuleId())
            .ruleName(rule.getName())
            .tenantId(rule.getTenantId())
            .priority(rule.getPriority())
            .version(rule.getVersion())
            .ruleType(rule.getRuleType())
            .conditionAst(condition)
            .actionAst(action)
            .activationGroup(rule.getActivationGroup())
            .ruleflowGroup(rule.getRuleflowGroup())
            .compiledAt(System.currentTimeMillis())
            .build();
    }

    /**
     * Abstract syntax tree node for conditions
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ConditionNode implements Serializable {
        private static final long serialVersionUID = 1L;
        
        private NodeType nodeType;
        private String operator;
        private Object value;
        private String variablePath;
        private List<ConditionNode> children;
        private String originalExpression;

        public enum NodeType {
            LITERAL,
            VARIABLE,
            COMPARISON,
            LOGICAL_AND,
            LOGICAL_OR,
            LOGICAL_NOT,
            FUNCTION_CALL,
            AGGREGATION
        }
    }

    /**
     * Abstract syntax tree node for actions
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ActionNode implements Serializable {
        private static final long serialVersionUID = 1L;
        
        private ActionType actionType;
        private String functionName;
        private List<Object> parameters;
        private List<ActionNode> children;
        private String originalExpression;

        public enum ActionType {
            FUNCTION_CALL,
            ASSIGNMENT,
            SEQUENCE,
            CONDITIONAL,
            LOG,
            TRIGGER_RULE
        }
    }
}
