package com.ruleengine.domain.model;

/**
 * Rule lifecycle status
 */
public enum RuleStatus {
    DRAFT,
    TESTING,
    SIMULATION,
    PENDING_APPROVAL,
    APPROVED,
    DEPLOYED,
    ROLLBACK,
    DEPRECATED,
    ARCHIVED
}
