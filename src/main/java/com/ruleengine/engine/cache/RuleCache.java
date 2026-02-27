package com.ruleengine.engine.cache;

import com.ruleengine.domain.model.Rule;
import com.ruleengine.domain.model.RuleStatus;
import com.ruleengine.engine.compiler.CompiledRule;
import com.ruleengine.engine.compiler.RuleCompiler;
import com.ruleengine.repository.RuleRepository;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * In-memory Rule Cache with hot-reload support.
 * 
 * Features:
 * - Tenant-isolated rule storage
 * - Compiled rule caching
 * - Hot-reload on Kafka events
 * - TTL-based expiration
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RuleCache {

    private final RuleRepository ruleRepository;
    private final RuleCompiler ruleCompiler;

    // Tenant -> List of compiled rules
    private final Map<String, List<CompiledRule>> tenantRules = new ConcurrentHashMap<>();
    
    // RuleId -> Compiled rule for quick lookup
    private final Cache<String, CompiledRule> ruleCache = Caffeine.newBuilder()
        .maximumSize(10_000)
        .expireAfterWrite(Duration.ofHours(1))
        .recordStats()
        .build();

    // Version tracking for cache invalidation
    private final Map<String, Integer> ruleVersions = new ConcurrentHashMap<>();

    @PostConstruct
    public void initialize() {
        log.info("Initializing rule cache...");
        loadAllActiveRules();
        log.info("Rule cache initialized with {} tenants", tenantRules.size());
    }

    /**
     * Load all active rules from database
     */
    public void loadAllActiveRules() {
        List<Rule> activeRules = ruleRepository.findByStatus(RuleStatus.DEPLOYED);
        
        Map<String, List<CompiledRule>> groupedRules = activeRules.stream()
            .filter(Rule::isEffective)
            .map(this::compileAndCache)
            .filter(Objects::nonNull)
            .collect(Collectors.groupingBy(CompiledRule::getTenantId));
        
        tenantRules.clear();
        tenantRules.putAll(groupedRules);
        
        log.info("Loaded {} active rules for {} tenants", activeRules.size(), groupedRules.size());
    }

    /**
     * Get all rules for a tenant
     */
    public List<CompiledRule> getRulesForTenant(String tenantId) {
        return tenantRules.getOrDefault(tenantId, Collections.emptyList());
    }

    /**
     * Get a specific rule by ID
     */
    public Optional<CompiledRule> getRule(String ruleId) {
        return Optional.ofNullable(ruleCache.getIfPresent(ruleId));
    }

    /**
     * Add or update a rule in cache
     */
    public void putRule(Rule rule) {
        if (rule.getStatus() == RuleStatus.DEPLOYED && rule.isEffective()) {
            CompiledRule compiled = compileAndCache(rule);
            if (compiled != null) {
                updateTenantRules(compiled);
            }
        } else {
            // Remove from cache if not deployable
            removeRule(rule.getRuleId(), rule.getTenantId());
        }
    }

    /**
     * Remove a rule from cache
     */
    public void removeRule(String ruleId, String tenantId) {
        ruleCache.invalidate(ruleId);
        ruleVersions.remove(ruleId);
        
        List<CompiledRule> rules = tenantRules.get(tenantId);
        if (rules != null) {
            rules.removeIf(r -> r.getRuleId().equals(ruleId));
        }
        
        log.debug("Removed rule {} from cache", ruleId);
    }

    /**
     * Invalidate all rules for a tenant
     */
    public void invalidateTenant(String tenantId) {
        List<CompiledRule> rules = tenantRules.remove(tenantId);
        if (rules != null) {
            rules.forEach(r -> {
                ruleCache.invalidate(r.getRuleId());
                ruleVersions.remove(r.getRuleId());
            });
        }
        log.info("Invalidated cache for tenant: {}", tenantId);
    }

    /**
     * Reload rules for a tenant
     */
    @Async
    public void reloadTenant(String tenantId) {
        log.info("Reloading rules for tenant: {}", tenantId);
        
        List<Rule> rules = ruleRepository.findByTenantIdAndStatus(tenantId, RuleStatus.DEPLOYED);
        
        List<CompiledRule> compiled = rules.stream()
            .filter(Rule::isEffective)
            .map(this::compileAndCache)
            .filter(Objects::nonNull)
            .toList();
        
        tenantRules.put(tenantId, new ArrayList<>(compiled));
        
        log.info("Reloaded {} rules for tenant: {}", compiled.size(), tenantId);
    }

    /**
     * Get cache statistics
     */
    public Map<String, Object> getStatistics() {
        var stats = ruleCache.stats();
        return Map.of(
            "hitCount", stats.hitCount(),
            "missCount", stats.missCount(),
            "hitRate", stats.hitRate(),
            "evictionCount", stats.evictionCount(),
            "totalRules", ruleCache.estimatedSize(),
            "tenantCount", tenantRules.size()
        );
    }

    /**
     * Compile rule and add to cache
     */
    private CompiledRule compileAndCache(Rule rule) {
        try {
            // Check version for change detection
            Integer cachedVersion = ruleVersions.get(rule.getRuleId());
            if (cachedVersion != null && cachedVersion.equals(rule.getVersion())) {
                return ruleCache.getIfPresent(rule.getRuleId());
            }

            CompiledRule compiled = ruleCompiler.compile(rule);
            ruleCache.put(rule.getRuleId(), compiled);
            ruleVersions.put(rule.getRuleId(), rule.getVersion());
            
            return compiled;
            
        } catch (Exception e) {
            log.error("Failed to compile rule {}: {}", rule.getRuleId(), e.getMessage());
            return null;
        }
    }

    /**
     * Update tenant rules list
     */
    private void updateTenantRules(CompiledRule compiled) {
        tenantRules.compute(compiled.getTenantId(), (tenantId, existing) -> {
            List<CompiledRule> rules = existing != null ? new ArrayList<>(existing) : new ArrayList<>();
            rules.removeIf(r -> r.getRuleId().equals(compiled.getRuleId()));
            rules.add(compiled);
            return rules;
        });
    }
}
