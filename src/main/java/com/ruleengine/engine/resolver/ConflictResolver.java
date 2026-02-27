package com.ruleengine.engine.resolver;

import com.ruleengine.engine.compiler.CompiledRule;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Conflict Resolution Strategy for rules.
 * 
 * Supports:
 * - Priority-based resolution
 * - Recency-based resolution
 * - Activation group handling
 * - Ruleflow grouping
 */
@Component
public class ConflictResolver {

    /**
     * Default resolution strategy
     */
    private ResolutionStrategy defaultStrategy = ResolutionStrategy.PRIORITY;

    /**
     * Resolve conflicts and return ordered rules
     */
    public List<CompiledRule> resolve(List<CompiledRule> rules) {
        return resolve(rules, defaultStrategy);
    }

    /**
     * Resolve conflicts with specified strategy
     */
    public List<CompiledRule> resolve(List<CompiledRule> rules, ResolutionStrategy strategy) {
        if (rules == null || rules.isEmpty()) {
            return Collections.emptyList();
        }

        // Group by ruleflow first if applicable
        Map<String, List<CompiledRule>> ruleflowGroups = groupByRuleflow(rules);
        
        List<CompiledRule> resolved = new ArrayList<>();
        
        // Process each ruleflow group
        for (Map.Entry<String, List<CompiledRule>> entry : ruleflowGroups.entrySet()) {
            List<CompiledRule> groupRules = entry.getValue();
            
            // Apply resolution strategy within each group
            List<CompiledRule> sortedGroup = switch (strategy) {
                case PRIORITY -> sortByPriority(groupRules);
                case RECENCY -> sortByRecency(groupRules);
                case SPECIFICITY -> sortBySpecificity(groupRules);
                case PRIORITY_RECENCY -> sortByPriorityThenRecency(groupRules);
            };
            
            resolved.addAll(sortedGroup);
        }
        
        return resolved;
    }

    /**
     * Group rules by ruleflow
     */
    private Map<String, List<CompiledRule>> groupByRuleflow(List<CompiledRule> rules) {
        // Use LinkedHashMap to maintain insertion order
        Map<String, List<CompiledRule>> groups = new LinkedHashMap<>();
        
        for (CompiledRule rule : rules) {
            String group = rule.getRuleflowGroup() != null ? rule.getRuleflowGroup() : "_default";
            groups.computeIfAbsent(group, k -> new ArrayList<>()).add(rule);
        }
        
        return groups;
    }

    /**
     * Sort by priority (higher priority first)
     */
    private List<CompiledRule> sortByPriority(List<CompiledRule> rules) {
        return rules.stream()
            .sorted(Comparator.comparingInt(CompiledRule::getPriority).reversed())
            .collect(Collectors.toList());
    }

    /**
     * Sort by recency (more recently compiled first)
     */
    private List<CompiledRule> sortByRecency(List<CompiledRule> rules) {
        return rules.stream()
            .sorted(Comparator.comparingLong(CompiledRule::getCompiledAt).reversed())
            .collect(Collectors.toList());
    }

    /**
     * Sort by specificity (more conditions = more specific)
     */
    private List<CompiledRule> sortBySpecificity(List<CompiledRule> rules) {
        return rules.stream()
            .sorted(Comparator.comparingInt(this::calculateSpecificity).reversed())
            .collect(Collectors.toList());
    }

    /**
     * Sort by priority, then by recency for same priority
     */
    private List<CompiledRule> sortByPriorityThenRecency(List<CompiledRule> rules) {
        return rules.stream()
            .sorted(Comparator
                .comparingInt(CompiledRule::getPriority).reversed()
                .thenComparingLong(CompiledRule::getCompiledAt).reversed())
            .collect(Collectors.toList());
    }

    /**
     * Calculate specificity score for a rule
     */
    private int calculateSpecificity(CompiledRule rule) {
        // Count conditions/operators in the expression
        String condition = rule.getConditionAst().getOriginalExpression();
        if (condition == null) return 0;
        
        int score = 0;
        score += countOccurrences(condition, "&&");
        score += countOccurrences(condition, "||");
        score += countOccurrences(condition, "==");
        score += countOccurrences(condition, ">");
        score += countOccurrences(condition, "<");
        
        return score;
    }

    private int countOccurrences(String str, String sub) {
        int count = 0;
        int idx = 0;
        while ((idx = str.indexOf(sub, idx)) != -1) {
            count++;
            idx += sub.length();
        }
        return count;
    }

    /**
     * Set default resolution strategy
     */
    public void setDefaultStrategy(ResolutionStrategy strategy) {
        this.defaultStrategy = strategy;
    }

    /**
     * Conflict resolution strategies
     */
    public enum ResolutionStrategy {
        /**
         * Higher priority rules fire first
         */
        PRIORITY,
        
        /**
         * More recently modified rules fire first
         */
        RECENCY,
        
        /**
         * More specific (more conditions) rules fire first
         */
        SPECIFICITY,
        
        /**
         * Priority first, then recency for ties
         */
        PRIORITY_RECENCY
    }
}
