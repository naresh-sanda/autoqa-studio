package com.autoqa.studio.ai;

import com.autoqa.studio.common.CryptoService;
import com.autoqa.studio.common.TenantContext;
import com.autoqa.studio.identity.AppSettingEntity;
import com.autoqa.studio.identity.AppSettingRepository;
import com.autoqa.studio.identity.AppSettingsService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class LlmGatewayService {

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(20))
            .build();

    private final PromptTemplateRegistry promptRegistry;
    private final AppSettingRepository settingRepository;
    private final CryptoService cryptoService;
    private final LlmAuditLogRepository auditRepository;
    private final ObjectMapper objectMapper;

    public LlmGatewayService(
            PromptTemplateRegistry promptRegistry,
            AppSettingRepository settingRepository,
            CryptoService cryptoService,
            LlmAuditLogRepository auditRepository,
            ObjectMapper objectMapper
    ) {
        this.promptRegistry = promptRegistry;
        this.settingRepository = settingRepository;
        this.cryptoService = cryptoService;
        this.auditRepository = auditRepository;
        this.objectMapper = objectMapper;
    }

    public <T> T invokeJson(String promptKey, String userPrompt, Class<T> responseType) {
        String tenantId = TenantContext.requireTenantId();
        Map<String, AppSettingEntity> settings = new HashMap<>();
        for (AppSettingEntity s : settingRepository.findByTenantId(tenantId)) {
            settings.put(s.getSettingKey(), s);
        }

        String provider = plain(settings.get(AppSettingsService.KEY_LLM_PROVIDER), "MOCK");
        String model = plain(settings.get(AppSettingsService.KEY_LLM_MODEL), "mock-deterministic-v1");
        String baseUrl = plain(settings.get(AppSettingsService.KEY_LLM_BASE_URL), "");
        String apiKey = decryptApiKey(settings.get(AppSettingsService.KEY_LLM_API_KEY));

        long start = System.currentTimeMillis();
        LlmAuditLogEntity audit = new LlmAuditLogEntity();
        audit.setTenantId(tenantId);
        audit.setPromptKey(promptKey);
        audit.setProvider(provider);
        audit.setModelName(model);

        try {
            String rawJson;
            if ("MOCK".equalsIgnoreCase(provider) || (apiKey == null && !"OLLAMA".equalsIgnoreCase(provider))) {
                rawJson = mockResponse(promptKey);
            } else {
                String systemPrompt = promptRegistry.getSystemPrompt(promptKey);
                rawJson = callOpenAiCompatible(provider, baseUrl, apiKey, model, systemPrompt, userPrompt);
            }

            T parsed = parseStrictJson(rawJson, responseType);
            audit.setSuccess(true);
            audit.setLatencyMs(System.currentTimeMillis() - start);
            auditRepository.save(audit);
            return parsed;
        } catch (Exception ex) {
            audit.setSuccess(false);
            audit.setErrorCode(ex.getClass().getSimpleName());
            audit.setLatencyMs(System.currentTimeMillis() - start);
            auditRepository.save(audit);
            throw new IllegalStateException("LLM invocation failed for " + promptKey + ": " + ex.getMessage(), ex);
        }
    }

    private String callOpenAiCompatible(
            String provider,
            String configuredBaseUrl,
            String apiKey,
            String model,
            String systemPrompt,
            String userPrompt
    ) throws Exception {
        String endpoint = resolveEndpoint(provider, configuredBaseUrl);
        Map<String, Object> body = Map.of(
                "model", model,
                "temperature", 0.1,
                "response_format", Map.of("type", "json_object"),
                "messages", List.of(
                        Map.of("role", "system", "content", systemPrompt),
                        Map.of("role", "user", "content", userPrompt)
                )
        );

        HttpRequest.Builder req = HttpRequest.newBuilder()
                .uri(URI.create(endpoint))
                .timeout(Duration.ofSeconds(45))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)));

        if (apiKey != null && !apiKey.isBlank()) {
            req.header("Authorization", "Bearer " + apiKey);
        }

        HttpResponse<String> resp = httpClient.send(req.build(), HttpResponse.BodyHandlers.ofString());
        if (resp.statusCode() >= 400) {
            throw new IllegalStateException("LLM HTTP " + resp.statusCode());
        }

        JsonNode root = objectMapper.readTree(resp.body());
        return root.path("choices").path(0).path("message").path("content").asText();
    }

    private <T> T parseStrictJson(String raw, Class<T> type) throws Exception {
        String cleaned = raw.trim();
        if (cleaned.startsWith("```")) {
            cleaned = cleaned.replaceAll("^```(?:json)?\\s*", "").replaceAll("\\s*```$", "");
        }
        return objectMapper.readValue(cleaned, type);
    }

    private String resolveEndpoint(String provider, String baseUrl) {
        if (baseUrl != null && !baseUrl.isBlank()) {
            return baseUrl.endsWith("/chat/completions") ? baseUrl : baseUrl.replaceAll("/$", "") + "/chat/completions";
        }
        return switch (provider.toUpperCase()) {
            case "GEMINI" -> "https://generativelanguage.googleapis.com/v1beta/openai/chat/completions";
            case "OLLAMA" -> "http://localhost:11434/v1/chat/completions";
            default -> "https://api.openai.com/v1/chat/completions";
        };
    }

    private String decryptApiKey(AppSettingEntity entity) {
        if (entity == null) return null;
        return entity.isEncrypted()
                ? cryptoService.decrypt(entity.getSettingValue(), entity.getIvB64())
                : entity.getSettingValue();
    }

    private static String plain(AppSettingEntity entity, String fallback) {
        return (entity == null || entity.isEncrypted()) ? fallback : entity.getSettingValue();
    }

    private String mockResponse(String promptKey) {
        return switch (promptKey) {
            case "NL_TO_TEST_STEPS_V1" -> """
                    {"title":"Compiled Scenario","testType":"UI","preconditions":["Target app reachable"],"steps":[
                      {"stepOrder":1,"actionType":"NAVIGATE","intentDescription":"Open target application","locatorStrategy":null,"locatorValue":null,"inputKey":null,"inputValue":"{{env.BASE_URL}}","config":{}},
                      {"stepOrder":2,"actionType":"ASSERT_VISIBLE","intentDescription":"Verify page body is visible","locatorStrategy":"CSS","locatorValue":"body","inputKey":null,"inputValue":null,"config":{}}
                    ]}
                    """;
            case "SELF_HEAL_LOCATOR_V1" -> """
                    {"found":true,"newStrategy":"ROLE","newLocator":"button[name='Submit']","confidenceScore":0.91,"reasoning":"Matched primary submit button via ARIA role in live snapshot."}
                    """;
            case "FAILURE_TRIAGE_V1" -> """
                    {"category":"LOCATOR_DRIFT","confidenceScore":0.85,"summary":"Target element timed out without backend HTTP 5xx errors.","suggestedFix":"Approve the self-healed locator or add a stable data-testid attribute.","isLikelyFlaky":false}
                    """;
            case "APP_EXPLORER_SUGGEST_V1" -> """
                    {"pagePurpose":"SaaS Application Page","suggestedCases":[
                      {"title":"Smoke: Core page renders cleanly","priority":"P0","category":"HAPPY_PATH","naturalLanguageScenario":"Navigate to page and verify primary heading and interactive controls are visible."},
                      {"title":"Validation: Reject empty form submission","priority":"P1","category":"VALIDATION","naturalLanguageScenario":"Submit primary form with blank required fields and assert validation error message."}
                    ]}
                    """;
            case "API_TEST_GENERATOR_V1" -> """
                    {"testCases":[{"title":"GET Endpoint 200 OK","priority":"P0","steps":[
                      {"stepOrder":1,"actionType":"API_REQUEST","intentDescription":"Call target API endpoint","inputValue":"{{env.API_BASE_URL}}/health","config":{"method":"GET"}},
                      {"stepOrder":2,"actionType":"ASSERT_STATUS","intentDescription":"Verify HTTP 200","inputValue":"200","config":{}}
                    ]}]}
                    """;
            default -> "{}";
        };
    }
}
