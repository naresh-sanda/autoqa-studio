package com.autoqa.studio.identity;

import com.autoqa.studio.common.CryptoService;
import com.autoqa.studio.common.TenantContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class AppSettingsService {

    public static final String KEY_LLM_PROVIDER = "llm.provider";
    public static final String KEY_LLM_MODEL = "llm.model";
    public static final String KEY_LLM_API_KEY = "llm.apiKey";
    public static final String KEY_LLM_BASE_URL = "llm.baseUrl";
    public static final String KEY_DEFAULT_TIMEOUT_MS = "execution.defaultTimeoutMs";
    public static final String KEY_DEFAULT_BROWSER = "execution.defaultBrowser";

    private static final Set<String> SENSITIVE_KEYS = Set.of(KEY_LLM_API_KEY);

    public record SettingsStatusResponse(
            boolean configured,
            String llmProvider,
            String llmModel,
            boolean hasApiKey
    ) {}

    public record StudioSettingsResponse(
            String llmProvider,
            String llmModel,
            String llmBaseUrl,
            boolean hasApiKey,
            String maskedApiKey,
            int defaultTimeoutMs,
            String defaultBrowser
    ) {}

    public record UpdateSettingsRequest(
            String llmProvider,
            String llmModel,
            String llmApiKey,
            String llmBaseUrl,
            Integer defaultTimeoutMs,
            String defaultBrowser
    ) {}

    private final AppSettingRepository repository;
    private final CryptoService cryptoService;

    public AppSettingsService(AppSettingRepository repository, CryptoService cryptoService) {
        this.repository = repository;
        this.cryptoService = cryptoService;
    }

    @Transactional(readOnly = true)
    public SettingsStatusResponse getStatus() {
        Map<String, AppSettingEntity> map = loadTenantSettings();
        String provider = plainValue(map.get(KEY_LLM_PROVIDER), null);
        String model = plainValue(map.get(KEY_LLM_MODEL), null);
        boolean hasApiKey = map.containsKey(KEY_LLM_API_KEY);
        boolean isLocalOrMock = "OLLAMA".equalsIgnoreCase(provider) || "MOCK".equalsIgnoreCase(provider);
        boolean configured = provider != null && !provider.isBlank() && (hasApiKey || isLocalOrMock);

        return new SettingsStatusResponse(configured, provider, model, hasApiKey);
    }

    @Transactional(readOnly = true)
    public StudioSettingsResponse getSettings() {
        Map<String, AppSettingEntity> map = loadTenantSettings();
        String provider = plainValue(map.get(KEY_LLM_PROVIDER), "OPENAI");
        String model = plainValue(map.get(KEY_LLM_MODEL), "gpt-4o-mini");
        String baseUrl = plainValue(map.get(KEY_LLM_BASE_URL), "");
        boolean hasApiKey = map.containsKey(KEY_LLM_API_KEY);
        int timeoutMs = Integer.parseInt(plainValue(map.get(KEY_DEFAULT_TIMEOUT_MS), "15000"));
        String browser = plainValue(map.get(KEY_DEFAULT_BROWSER), "CHROMIUM");

        return new StudioSettingsResponse(
                provider,
                model,
                baseUrl,
                hasApiKey,
                hasApiKey ? "••••••••••••" : "",
                timeoutMs,
                browser
        );
    }

    @Transactional
    public StudioSettingsResponse updateSettings(UpdateSettingsRequest request) {
        String tenantId = TenantContext.requireTenantId();

        if (request.llmProvider() != null && !request.llmProvider().isBlank()) {
            upsert(tenantId, KEY_LLM_PROVIDER, request.llmProvider().trim().toUpperCase());
        }
        if (request.llmModel() != null && !request.llmModel().isBlank()) {
            upsert(tenantId, KEY_LLM_MODEL, request.llmModel().trim());
        }
        if (request.llmApiKey() != null && !request.llmApiKey().isBlank()) {
            upsert(tenantId, KEY_LLM_API_KEY, request.llmApiKey().trim());
        }
        if (request.llmBaseUrl() != null) {
            upsert(tenantId, KEY_LLM_BASE_URL, request.llmBaseUrl().trim());
        }
        if (request.defaultTimeoutMs() != null && request.defaultTimeoutMs() >= 1000) {
            upsert(tenantId, KEY_DEFAULT_TIMEOUT_MS, String.valueOf(request.defaultTimeoutMs()));
        }
        if (request.defaultBrowser() != null && !request.defaultBrowser().isBlank()) {
            upsert(tenantId, KEY_DEFAULT_BROWSER, request.defaultBrowser().trim().toUpperCase());
        }

        return getSettings();
    }

    private void upsert(String tenantId, String key, String rawValue) {
        AppSettingEntity entity = repository.findById(new AppSettingId(tenantId, key))
                .orElseGet(() -> {
                    AppSettingEntity created = new AppSettingEntity();
                    created.setTenantId(tenantId);
                    created.setSettingKey(key);
                    return created;
                });

        if (SENSITIVE_KEYS.contains(key)) {
            CryptoService.EncryptedPayload encrypted = cryptoService.encrypt(rawValue);
            entity.setSettingValue(encrypted.ciphertextB64());
            entity.setIvB64(encrypted.ivB64());
            entity.setEncrypted(true);
        } else {
            entity.setSettingValue(rawValue);
            entity.setIvB64(null);
            entity.setEncrypted(false);
        }

        repository.save(entity);
    }

    private Map<String, AppSettingEntity> loadTenantSettings() {
        String tenantId = TenantContext.requireTenantId();
        List<AppSettingEntity> items = repository.findByTenantId(tenantId);
        Map<String, AppSettingEntity> map = new LinkedHashMap<>();
        for (AppSettingEntity item : items) {
            map.put(item.getSettingKey(), item);
        }
        return map;
    }

    private static String plainValue(AppSettingEntity entity, String defaultValue) {
        if (entity == null || entity.isEncrypted()) {
            return defaultValue;
        }
        return entity.getSettingValue();
    }
}
