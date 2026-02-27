package com.ruleengine;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * Rule Engine Platform - Main Application Entry Point
 * 
 * Enterprise-grade, horizontally scalable Rule Engine platform
 * supporting multi-tenant isolation, hot rule updates, and GenAI integration.
 */
@SpringBootApplication
@EnableCaching
@EnableAsync
public class RuleEngineApplication {

    public static void main(String[] args) {
        SpringApplication.run(RuleEngineApplication.class, args);
    }
}
