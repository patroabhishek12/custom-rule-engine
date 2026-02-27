package com.ruleengine.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruleengine.api.dto.CreateRuleRequest;
import com.ruleengine.domain.model.RuleType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration tests for Rule API
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
class RuleApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @WithMockUser
    void shouldCreateRule() throws Exception {
        CreateRuleRequest request = CreateRuleRequest.builder()
            .ruleId("TEST-001")
            .name("Test Rule")
            .description("A test rule")
            .priority(10)
            .ruleType(RuleType.SIMPLE)
            .conditionExpression("amount > 10000")
            .actionExpression("applyFee(2.5)")
            .build();

        mockMvc.perform(post("/api/v1/rules")
                .contentType(MediaType.APPLICATION_JSON)
                .header("X-Tenant-Id", "test-tenant")
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.ruleId").value("TEST-001"))
            .andExpect(jsonPath("$.status").value("DRAFT"));
    }

    @Test
    @WithMockUser
    void shouldGetRulesForTenant() throws Exception {
        mockMvc.perform(get("/api/v1/rules")
                .header("X-Tenant-Id", "test-tenant"))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_JSON));
    }

    @Test
    @WithMockUser
    void shouldValidateRule() throws Exception {
        CreateRuleRequest request = CreateRuleRequest.builder()
            .ruleId("VALIDATE-001")
            .name("Validation Test")
            .priority(5)
            .ruleType(RuleType.SIMPLE)
            .conditionExpression("amount > 100")
            .actionExpression("log('validated')")
            .build();

        mockMvc.perform(post("/api/v1/rules/validate")
                .contentType(MediaType.APPLICATION_JSON)
                .header("X-Tenant-Id", "test-tenant")
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.valid").value(true));
    }
}
