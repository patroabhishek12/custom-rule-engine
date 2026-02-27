package com.ruleengine.service;

import com.ruleengine.domain.model.*;
import com.ruleengine.engine.cache.RuleCache;
import com.ruleengine.engine.compiler.RuleCompiler;
import com.ruleengine.engine.compiler.RuleCompiler.ValidationResult;
import com.ruleengine.repository.RuleAuditLogRepository;
import com.ruleengine.repository.RuleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Service for Rule lifecycle management
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RuleService {

    private final RuleRepository ruleRepository;
    private final RuleAuditLogRepository auditLogRepository;
    private final RuleCompiler ruleCompiler;
    private final RuleCache ruleCache;

    /**
     * Create a new rule
     */
    @Transactional
    public Rule createRule(Rule rule, String userId) {
        log.info("Creating rule: {} for tenant: {}", rule.getRuleId(), rule.getTenantId());
        
        // Validate rule syntax
        ValidationResult validation = ruleCompiler.validate(rule);
        if (!validation.isValid()) {
            throw new RuleValidationException("Invalid rule: " + String.join(", ", validation.getErrors()));
        }
        
        // Set initial status
        if (rule.getStatus() == null) {
            rule.setStatus(RuleStatus.DRAFT);
        }
        rule.setCreatedBy(userId);
        rule.setUpdatedBy(userId);
        
        Rule saved = ruleRepository.save(rule);
        
        // Audit log
        createAuditLog(saved, RuleAuditLog.AuditAction.CREATED, null, userId);
        
        return saved;
    }

    /**
     * Update an existing rule
     */
    @Transactional
    public Rule updateRule(String ruleId, Rule updates, String userId) {
        Rule existing = ruleRepository.findByRuleId(ruleId)
            .orElseThrow(() -> new RuleNotFoundException("Rule not found: " + ruleId));
        
        // Validate updates
        ValidationResult validation = ruleCompiler.validate(updates);
        if (!validation.isValid()) {
            throw new RuleValidationException("Invalid rule: " + String.join(", ", validation.getErrors()));
        }
        
        String previousValue = existing.getConditionExpression();
        
        // Update fields
        existing.setName(updates.getName());
        existing.setDescription(updates.getDescription());
        existing.setPriority(updates.getPriority());
        existing.setConditionExpression(updates.getConditionExpression());
        existing.setActionExpression(updates.getActionExpression());
        existing.setEffectiveFrom(updates.getEffectiveFrom());
        existing.setEffectiveTo(updates.getEffectiveTo());
        existing.setTags(updates.getTags());
        existing.setActivationGroup(updates.getActivationGroup());
        existing.setRuleflowGroup(updates.getRuleflowGroup());
        existing.setVersion(existing.getVersion() + 1);
        existing.setUpdatedBy(userId);
        
        Rule saved = ruleRepository.save(existing);
        
        // Update cache if deployed
        if (saved.getStatus() == RuleStatus.DEPLOYED) {
            ruleCache.putRule(saved);
        }
        
        // Audit log
        createAuditLog(saved, RuleAuditLog.AuditAction.UPDATED, previousValue, userId);
        
        return saved;
    }

    /**
     * Change rule status
     */
    @Transactional
    public Rule changeStatus(String ruleId, RuleStatus newStatus, String userId) {
        Rule rule = ruleRepository.findByRuleId(ruleId)
            .orElseThrow(() -> new RuleNotFoundException("Rule not found: " + ruleId));
        
        RuleStatus oldStatus = rule.getStatus();
        rule.setStatus(newStatus);
        rule.setUpdatedBy(userId);
        
        Rule saved = ruleRepository.save(rule);
        
        // Update cache based on status
        if (newStatus == RuleStatus.DEPLOYED) {
            ruleCache.putRule(saved);
        } else if (oldStatus == RuleStatus.DEPLOYED) {
            ruleCache.removeRule(ruleId, rule.getTenantId());
        }
        
        // Audit log
        createAuditLog(saved, RuleAuditLog.AuditAction.STATUS_CHANGED, oldStatus.name(), userId);
        
        log.info("Rule {} status changed: {} -> {}", ruleId, oldStatus, newStatus);
        return saved;
    }

    /**
     * Deploy a rule
     */
    @Transactional
    public Rule deployRule(String ruleId, String userId) {
        return changeStatus(ruleId, RuleStatus.DEPLOYED, userId);
    }

    /**
     * Rollback a rule to previous version
     */
    @Transactional
    public Rule rollbackRule(String ruleId, int targetVersion, String userId) {
        List<Rule> versions = ruleRepository.findAllVersions(ruleId);
        
        Rule targetRule = versions.stream()
            .filter(r -> r.getVersion() == targetVersion)
            .findFirst()
            .orElseThrow(() -> new RuleNotFoundException("Version not found: " + targetVersion));
        
        Rule current = versions.get(0);
        
        current.setConditionExpression(targetRule.getConditionExpression());
        current.setActionExpression(targetRule.getActionExpression());
        current.setPriority(targetRule.getPriority());
        current.setVersion(current.getVersion() + 1);
        current.setStatus(RuleStatus.ROLLBACK);
        current.setUpdatedBy(userId);
        
        Rule saved = ruleRepository.save(current);
        
        // Update cache
        ruleCache.removeRule(ruleId, current.getTenantId());
        
        // Audit log
        createAuditLog(saved, RuleAuditLog.AuditAction.ROLLBACK, "v" + targetVersion, userId);
        
        log.info("Rule {} rolled back to version {}", ruleId, targetVersion);
        return saved;
    }

    /**
     * Delete a rule
     */
    @Transactional
    public void deleteRule(String ruleId, String userId) {
        Rule rule = ruleRepository.findByRuleId(ruleId)
            .orElseThrow(() -> new RuleNotFoundException("Rule not found: " + ruleId));
        
        // Remove from cache
        ruleCache.removeRule(ruleId, rule.getTenantId());
        
        // Soft delete - change status to ARCHIVED
        rule.setStatus(RuleStatus.ARCHIVED);
        rule.setUpdatedBy(userId);
        ruleRepository.save(rule);
        
        // Audit log
        createAuditLog(rule, RuleAuditLog.AuditAction.DELETED, null, userId);
        
        log.info("Rule {} deleted", ruleId);
    }

    /**
     * Get rule by ID
     */
    public Optional<Rule> getRule(String ruleId) {
        return ruleRepository.findByRuleId(ruleId);
    }

    /**
     * Get rules for tenant
     */
    public List<Rule> getRulesForTenant(String tenantId) {
        return ruleRepository.findByTenantId(tenantId);
    }

    /**
     * Get rules by status
     */
    public List<Rule> getRulesByStatus(String tenantId, RuleStatus status) {
        return ruleRepository.findByTenantIdAndStatus(tenantId, status);
    }

    /**
     * Validate rule syntax
     */
    public ValidationResult validateRule(Rule rule) {
        return ruleCompiler.validate(rule);
    }

    /**
     * Get rule versions
     */
    public List<Rule> getRuleVersions(String ruleId) {
        return ruleRepository.findAllVersions(ruleId);
    }

    /**
     * Create audit log entry
     */
    private void createAuditLog(Rule rule, RuleAuditLog.AuditAction action, String previousValue, String userId) {
        RuleAuditLog auditLog = RuleAuditLog.builder()
            .tenantId(rule.getTenantId())
            .ruleId(rule.getRuleId())
            .action(action)
            .previousValue(previousValue)
            .newValue(rule.getConditionExpression())
            .userId(userId)
            .build();
        
        auditLogRepository.save(auditLog);
    }

    // Exception classes
    public static class RuleNotFoundException extends RuntimeException {
        public RuleNotFoundException(String message) {
            super(message);
        }
    }

    public static class RuleValidationException extends RuntimeException {
        public RuleValidationException(String message) {
            super(message);
        }
    }
}
