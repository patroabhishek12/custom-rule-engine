package com.ruleengine.repository;

import com.ruleengine.domain.model.RuleAuditLog;
import com.ruleengine.domain.model.RuleAuditLog.AuditAction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

/**
 * Repository for Rule Audit Logs
 */
@Repository
public interface RuleAuditLogRepository extends JpaRepository<RuleAuditLog, String> {

    /**
     * Find audit logs by tenant
     */
    Page<RuleAuditLog> findByTenantId(String tenantId, Pageable pageable);

    /**
     * Find audit logs for a specific rule
     */
    List<RuleAuditLog> findByRuleIdOrderByTimestampDesc(String ruleId);

    /**
     * Find audit logs by action type
     */
    List<RuleAuditLog> findByTenantIdAndAction(String tenantId, AuditAction action);

    /**
     * Find audit logs within time range
     */
    List<RuleAuditLog> findByTenantIdAndTimestampBetween(String tenantId, Instant start, Instant end);

    /**
     * Find by correlation ID
     */
    List<RuleAuditLog> findByCorrelationId(String correlationId);
}
