package com.ruleengine.engine.executor;

import com.ruleengine.domain.model.*;
import com.ruleengine.engine.cache.RuleCache;
import com.ruleengine.engine.compiler.CompiledRule;
import com.ruleengine.engine.expression.MvelExpressionParser;
import com.ruleengine.engine.resolver.ConflictResolver;
import com.ruleengine.engine.trace.TraceGenerator;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Core Rule Execution Engine.
 * 
 * Features:
 * - Sequential indexed AST execution (default)
 * - Conflict resolution
 * - Execution tracing
 * - Multi-tenant isolation
 * - Stateless and stateful modes
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RuleExecutionEngine {

    private final RuleCache ruleCache;
    private final MvelExpressionParser expressionParser;
    private final ConflictResolver conflictResolver;
    private final TraceGenerator traceGenerator;
    private final MeterRegistry meterRegistry;
    private final ActionExecutor actionExecutor;

    // Session store for stateful execution
    private final Map<String, SessionState> sessions = new ConcurrentHashMap<>();

    /**
     * Execute rules against provided facts
     */
    public ExecutionResult execute(ExecutionRequest request) {
        Timer.Sample timer = Timer.start(meterRegistry);
        String executionId = UUID.randomUUID().toString();
        
        log.debug("Starting rule execution: {} for tenant: {}", executionId, request.getTenantId());
        
        ExecutionResult result = ExecutionResult.builder()
            .executionId(executionId)
            .tenantId(request.getTenantId())
            .timestamp(Instant.now())
            .simulation(request.isSimulation())
            .build();

        try {
            // Get applicable rules for tenant
            List<CompiledRule> rules = getApplicableRules(request);
            result.setRulesEvaluated(rules.size());

            if (rules.isEmpty()) {
                log.debug("No applicable rules found for tenant: {}", request.getTenantId());
                return result;
            }

            // Build execution context
            Map<String, Object> context = buildContext(request);

            // Handle stateful session
            if (request.getExecutionMode() == ExecutionMode.STATEFUL) {
                SessionState session = getOrCreateSession(request.getSessionId(), request.getTenantId());
                context.putAll(session.getFacts());
            }

            // Resolve conflicts and order rules
            List<CompiledRule> orderedRules = conflictResolver.resolve(rules);

            // Execute rules
            int triggeredCount = 0;
            Set<String> firedActivationGroups = new HashSet<>();

            for (CompiledRule rule : orderedRules) {
                // Check max rules limit
                if (request.getMaxRulesToTrigger() > 0 && triggeredCount >= request.getMaxRulesToTrigger()) {
                    break;
                }

                // Check activation group
                if (rule.getActivationGroup() != null && 
                    firedActivationGroups.contains(rule.getActivationGroup())) {
                    continue;
                }

                // Evaluate rule
                ExecutionResult.RuleExecutionDetail detail = evaluateRule(rule, context, request.isEnableTrace());
                
                if (detail.isTriggered()) {
                    triggeredCount++;
                    result.addTriggeredRule(detail);

                    if (rule.getActivationGroup() != null) {
                        firedActivationGroups.add(rule.getActivationGroup());
                    }

                    // Execute action if not simulation
                    if (!request.isSimulation()) {
                        ExecutionResult.ActionResult actionResult = executeAction(rule, context);
                        result.addAction(actionResult);
                    }
                }

                // Add trace if enabled
                if (request.isEnableTrace()) {
                    result.addTrace(traceGenerator.createTraceEntry(rule, detail, context));
                }
            }

            result.setRulesTriggered(triggeredCount);

            // Update session state for stateful mode
            if (request.getExecutionMode() == ExecutionMode.STATEFUL) {
                updateSession(request.getSessionId(), context);
            }

        } catch (Exception e) {
            log.error("Rule execution failed: {}", executionId, e);
            result.getErrors().add("Execution failed: " + e.getMessage());
        } finally {
            long executionTime = timer.stop(Timer.builder("rule.execution")
                .tag("tenant", request.getTenantId())
                .tag("simulation", String.valueOf(request.isSimulation()))
                .register(meterRegistry));
            result.setExecutionTimeMs(executionTime / 1_000_000);
            
            log.debug("Rule execution completed: {} in {}ms, triggered: {}/{}", 
                executionId, result.getExecutionTimeMs(), 
                result.getRulesTriggered(), result.getRulesEvaluated());
        }

        return result;
    }

    /**
     * Get applicable rules for the request
     */
    private List<CompiledRule> getApplicableRules(ExecutionRequest request) {
        List<CompiledRule> rules = ruleCache.getRulesForTenant(request.getTenantId());

        // Filter by rule IDs if specified
        if (request.getRuleIds() != null && !request.getRuleIds().isEmpty()) {
            rules = rules.stream()
                .filter(r -> request.getRuleIds().contains(r.getRuleId()))
                .toList();
        }

        // Filter by tags if specified
        if (request.getTags() != null && !request.getTags().isEmpty()) {
            // TODO: Implement tag filtering
        }

        return rules;
    }

    /**
     * Build execution context from request
     */
    private Map<String, Object> buildContext(ExecutionRequest request) {
        Map<String, Object> context = new HashMap<>();
        
        // Add primary fact
        Fact fact = request.getFact();
        context.putAll(fact.getAttributes());
        context.put(fact.getFactType(), fact.getAttributes());
        
        // Add context facts
        if (request.getContextFacts() != null) {
            request.getContextFacts().forEach((key, f) -> {
                context.put(key, f.getAttributes());
            });
        }
        
        // Add metadata
        context.put("_tenantId", request.getTenantId());
        context.put("_timestamp", System.currentTimeMillis());
        context.put("_executionMode", request.getExecutionMode().name());
        
        return context;
    }

    /**
     * Evaluate a single rule
     */
    private ExecutionResult.RuleExecutionDetail evaluateRule(
            CompiledRule rule, 
            Map<String, Object> context,
            boolean enableTrace) {
        
        long startNs = System.nanoTime();
        boolean triggered = false;
        String conditionResult = "NOT_EVALUATED";
        Map<String, Object> conditionValues = enableTrace ? new HashMap<>() : null;

        try {
            // Evaluate condition expression
            triggered = expressionParser.evaluateCondition(
                rule.getConditionAst().getOriginalExpression(), 
                context
            );
            conditionResult = triggered ? "TRUE" : "FALSE";
            
        } catch (Exception e) {
            log.warn("Condition evaluation failed for rule {}: {}", rule.getRuleId(), e.getMessage());
            conditionResult = "ERROR: " + e.getMessage();
        }

        long evaluationTimeNs = System.nanoTime() - startNs;

        return ExecutionResult.RuleExecutionDetail.builder()
            .ruleId(rule.getRuleId())
            .ruleName(rule.getRuleName())
            .priority(rule.getPriority())
            .evaluationTimeNs(evaluationTimeNs)
            .triggered(triggered)
            .conditionResult(conditionResult)
            .conditionValues(conditionValues)
            .build();
    }

    /**
     * Execute rule action
     */
    private ExecutionResult.ActionResult executeAction(CompiledRule rule, Map<String, Object> context) {
        return actionExecutor.execute(rule, context);
    }

    /**
     * Get or create session for stateful execution
     */
    private SessionState getOrCreateSession(String sessionId, String tenantId) {
        return sessions.computeIfAbsent(sessionId, id -> 
            SessionState.builder()
                .sessionId(id)
                .tenantId(tenantId)
                .createdAt(Instant.now())
                .facts(new HashMap<>())
                .build()
        );
    }

    /**
     * Update session state
     */
    private void updateSession(String sessionId, Map<String, Object> context) {
        SessionState session = sessions.get(sessionId);
        if (session != null) {
            session.getFacts().putAll(context);
            session.setLastAccessedAt(Instant.now());
        }
    }

    /**
     * Clear session
     */
    public void clearSession(String sessionId) {
        sessions.remove(sessionId);
    }

    @lombok.Data
    @lombok.Builder
    private static class SessionState {
        private String sessionId;
        private String tenantId;
        private Instant createdAt;
        private Instant lastAccessedAt;
        private Map<String, Object> facts;
    }
}
