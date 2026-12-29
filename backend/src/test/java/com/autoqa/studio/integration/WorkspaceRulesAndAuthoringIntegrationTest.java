package com.autoqa.studio.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class WorkspaceRulesAndAuthoringIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void fullSprint2ProjectVaultRulesAndAuthoringFlow() throws Exception {
        String loginBody = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@autoqa.local\",\"password\":\"Admin@123!\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String token = objectMapper.readTree(loginBody).get("accessToken").asText();

        // 1. Create Project
        String projectBody = mockMvc.perform(post("/api/v1/projects")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Enterprise CRM",
                                  "description": "Core SaaS CRM",
                                  "globalRules": "Prefer data-testid locators",
                                  "appType": "HYBRID"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Enterprise CRM"))
                .andReturn().getResponse().getContentAsString();
        String projectId = objectMapper.readTree(projectBody).get("id").asText();

        // 2. Store Encrypted Secret and verify masked read
        mockMvc.perform(post("/api/v1/projects/" + projectId + "/secrets")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"secretKey\":\"CRM_ADMIN_PASS\",\"secretValue\":\"SuperSecret#99\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.secretKey").value("CRM_ADMIN_PASS"))
                .andExpect(jsonPath("$.maskedValue").value("••••••••••••"));

        // 3. Apply Built-In Rule Pack to Project & resolve effective rules
        mockMvc.perform(post("/api/v1/rule-packs/ENTERPRISE_SAAS_DEFAULT/apply")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"scopeLevel\":\"PROJECT\",\"scopeId\":\"" + projectId + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)));

        mockMvc.perform(get("/api/v1/rules/effective")
                        .param("projectId", projectId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.aiInstructions", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$.executableGuardrails", hasSize(greaterThanOrEqualTo(2))));

        // 4. Create Suite, Test Case with inputPayloadJson, and Ordered Steps with inputKey
        String suiteBody = mockMvc.perform(post("/api/v1/projects/" + projectId + "/suites")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Login & Billing Smoke\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String suiteId = objectMapper.readTree(suiteBody).get("id").asText();

        String caseBody = mockMvc.perform(post("/api/v1/suites/" + suiteId + "/cases")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Admin logs into CRM",
                                  "naturalLangPrompt": "Open login, fill email & password, assert dashboard visible",
                                  "inputPayloadJson": "{\\"userEmail\\":\\"qa@crm.local\\"}",
                                  "testType": "UI",
                                  "priority": "P0"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String caseId = objectMapper.readTree(caseBody).get("id").asText();

        mockMvc.perform(put("/api/v1/cases/" + caseId + "/steps")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "steps": [
                                    {
                                      "actionType": "NAVIGATE",
                                      "intentDescription": "Open login page",
                                      "inputValue": "{{env.BASE_URL}}/login"
                                    },
                                    {
                                      "actionType": "FILL",
                                      "intentDescription": "Enter user email",
                                      "locatorStrategy": "ROLE",
                                      "locatorValue": "textbox[name='Email']",
                                      "inputKey": "userEmail"
                                    }
                                  ]
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[1].inputKey").value("userEmail"));
    }
}
