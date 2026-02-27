package com.ruleengine.domain.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

/**
 * Audit log entry for rule changes and executions
 */
@Entity
@Table(name = "rule_audit_logs", indexes = {
    @Index(name = "idx_audit_tenant", columnList = "tenantId"),
    @Index(name = "idx_audit_rule", columnList = "ruleId"),
    @Index(name = "idx_audit_timestamp", columnList = "timestamp")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RuleAuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false)
    private String tenantId;

    private String ruleId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AuditAction action;

    @Column(columnDefinition = "TEXT")
    private String previousValue;

    @Column(columnDefinition = "TEXT")
    private String newValue;

    private String userId;

    @Column(nullable = false)
    private Instant timestamp;

    private String correlationId;

    @Column(columnDefinition = "TEXT")
    private String metadata;

    @PrePersist
    protected void onCreate() {
        if (timestamp == null) {
            timestamp = Instant.now();
        }
    }

    public enum AuditAction {
        CREATED,
        UPDATED,
        DELETED,
        STATUS_CHANGED,
        DEPLOYED,
        ROLLBACK,
        EXECUTED,
        SIMULATION
    }
}
