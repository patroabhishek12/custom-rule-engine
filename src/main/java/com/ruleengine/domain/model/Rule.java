package com.ruleengine.domain.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;
import java.util.Set;

/**
 * Core Rule entity representing a business rule in the system.
 * Rules are tenant-isolated and versioned.
 */
@Entity
@Table(name = "rules", indexes = {
    @Index(name = "idx_rule_tenant", columnList = "tenantId"),
    @Index(name = "idx_rule_status", columnList = "status"),
    @Index(name = "idx_rule_effective", columnList = "effectiveFrom, effectiveTo")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Rule {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false, unique = true)
    private String ruleId;

    @Column(nullable = false)
    private String tenantId;

    @Column(nullable = false)
    private String name;

    private String description;

    @Column(nullable = false)
    private Integer priority;

    @Column(nullable = false)
    private Integer version;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RuleStatus status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RuleType ruleType;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String conditionExpression;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String actionExpression;

    private Instant effectiveFrom;

    private Instant effectiveTo;

    @ElementCollection
    @CollectionTable(name = "rule_tags", joinColumns = @JoinColumn(name = "rule_id"))
    @Column(name = "tag")
    private Set<String> tags;

    private String activationGroup;

    private String ruleflowGroup;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    private String createdBy;

    private String updatedBy;

    @PrePersist
    protected void onCreate() {
        createdAt = Instant.now();
        updatedAt = Instant.now();
        if (version == null) {
            version = 1;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }

    /**
     * Check if the rule is currently effective
     */
    public boolean isEffective() {
        Instant now = Instant.now();
        boolean afterStart = effectiveFrom == null || !now.isBefore(effectiveFrom);
        boolean beforeEnd = effectiveTo == null || !now.isAfter(effectiveTo);
        return afterStart && beforeEnd && status == RuleStatus.DEPLOYED;
    }
}
