package com.ruleengine.repository;

import com.ruleengine.domain.model.Rule;
import com.ruleengine.domain.model.RuleStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Repository for Rule entities
 */
@Repository
public interface RuleRepository extends JpaRepository<Rule, String> {

    /**
     * Find rule by ruleId
     */
    Optional<Rule> findByRuleId(String ruleId);

    /**
     * Find all rules for a tenant
     */
    List<Rule> findByTenantId(String tenantId);

    /**
     * Find rules by tenant and status
     */
    List<Rule> findByTenantIdAndStatus(String tenantId, RuleStatus status);

    /**
     * Find all rules with specific status
     */
    List<Rule> findByStatus(RuleStatus status);

    /**
     * Find effective rules for a tenant
     */
    @Query("SELECT r FROM Rule r WHERE r.tenantId = :tenantId " +
           "AND r.status = 'DEPLOYED' " +
           "AND (r.effectiveFrom IS NULL OR r.effectiveFrom <= :now) " +
           "AND (r.effectiveTo IS NULL OR r.effectiveTo >= :now)")
    List<Rule> findEffectiveRules(@Param("tenantId") String tenantId, @Param("now") Instant now);

    /**
     * Find rules by tag
     */
    @Query("SELECT r FROM Rule r JOIN r.tags t WHERE r.tenantId = :tenantId AND t = :tag")
    List<Rule> findByTenantIdAndTag(@Param("tenantId") String tenantId, @Param("tag") String tag);

    /**
     * Find all versions of a rule
     */
    @Query("SELECT r FROM Rule r WHERE r.ruleId = :ruleId ORDER BY r.version DESC")
    List<Rule> findAllVersions(@Param("ruleId") String ruleId);

    /**
     * Check if rule exists for tenant
     */
    boolean existsByRuleIdAndTenantId(String ruleId, String tenantId);

    /**
     * Count rules by tenant and status
     */
    long countByTenantIdAndStatus(String tenantId, RuleStatus status);

    /**
     * Find rules by activation group
     */
    List<Rule> findByTenantIdAndActivationGroup(String tenantId, String activationGroup);

    /**
     * Find rules by ruleflow group
     */
    List<Rule> findByTenantIdAndRuleflowGroup(String tenantId, String ruleflowGroup);
}
