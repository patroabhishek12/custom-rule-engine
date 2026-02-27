package com.ruleengine.service;

import com.ruleengine.domain.model.*;
import com.ruleengine.engine.executor.RuleExecutionEngine;
import com.ruleengine.repository.RuleAuditLogRepository;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Service for rule execution operations
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ExecutionService {

    private final RuleExecutionEngine executionEngine;
    private final RuleAuditLogRepository auditLogRepository;
    private final MeterRegistry meterRegistry;

    /**
     * Execute rules against facts
     */
    public ExecutionResult execute(ExecutionRequest request) {
        log.debug("Executing rules for tenant: {}, mode: {}", 
            request.getTenantId(), request.getExecutionMode());
        
        Timer.Sample timer = Timer.start(meterRegistry);
        
        ExecutionResult result = executionEngine.execute(request);
        
        timer.stop(Timer.builder("rule.execution.service")
            .tag("tenant", request.getTenantId())
            .tag("mode", request.getExecutionMode().name())
            .register(meterRegistry));
        
        // Record metrics
        meterRegistry.counter("rule.execution.total", 
            "tenant", request.getTenantId()).increment();
        meterRegistry.counter("rule.triggered.total",
            "tenant", request.getTenantId()).increment(result.getRulesTriggered());
        
        // Audit execution if not simulation
        if (!request.isSimulation()) {
            logExecution(request, result);
        }
        
        return result;
    }

    /**
     * Simulate rule execution (dry-run)
     */
    public ExecutionResult simulate(ExecutionRequest request) {
        request.setSimulation(true);
        return execute(request);
    }

    /**
     * Bulk simulation with multiple fact sets
     */
    public List<ExecutionResult> bulkSimulate(String tenantId, List<Fact> facts) {
        List<ExecutionResult> results = new ArrayList<>();
        
        for (Fact fact : facts) {
            ExecutionRequest request = ExecutionRequest.builder()
                .tenantId(tenantId)
                .fact(fact)
                .simulation(true)
                .enableTrace(true)
                .build();
            
            results.add(execute(request));
        }
        
        return results;
    }

    /**
     * What-if analysis - simulate with modified facts
     */
    public Map<String, ExecutionResult> whatIfAnalysis(
            String tenantId, 
            Fact baseFact, 
            Map<String, Map<String, Object>> scenarios) {
        
        Map<String, ExecutionResult> results = new HashMap<>();
        
        // Execute base scenario
        ExecutionRequest baseRequest = ExecutionRequest.builder()
            .tenantId(tenantId)
            .fact(baseFact)
            .simulation(true)
            .enableTrace(true)
            .build();
        results.put("base", execute(baseRequest));
        
        // Execute each scenario
        for (Map.Entry<String, Map<String, Object>> scenario : scenarios.entrySet()) {
            Fact modifiedFact = Fact.builder()
                .factId(baseFact.getFactId())
                .factType(baseFact.getFactType())
                .tenantId(tenantId)
                .timestamp(System.currentTimeMillis())
                .attributes(new HashMap<>(baseFact.getAttributes()))
                .build();
            
            modifiedFact.getAttributes().putAll(scenario.getValue());
            
            ExecutionRequest scenarioRequest = ExecutionRequest.builder()
                .tenantId(tenantId)
                .fact(modifiedFact)
                .simulation(true)
                .enableTrace(true)
                .build();
            
            results.put(scenario.getKey(), execute(scenarioRequest));
        }
        
        return results;
    }

    /**
     * Clear stateful session
     */
    public void clearSession(String sessionId) {
        executionEngine.clearSession(sessionId);
    }

    /**
     * Log execution for audit
     */
    private void logExecution(ExecutionRequest request, ExecutionResult result) {
        RuleAuditLog auditLog = RuleAuditLog.builder()
            .tenantId(request.getTenantId())
            .action(RuleAuditLog.AuditAction.EXECUTED)
            .correlationId(result.getExecutionId())
            .metadata(String.format("evaluated=%d, triggered=%d, time=%dms",
                result.getRulesEvaluated(),
                result.getRulesTriggered(),
                result.getExecutionTimeMs()))
            .build();
        
        auditLogRepository.save(auditLog);
    }
}
