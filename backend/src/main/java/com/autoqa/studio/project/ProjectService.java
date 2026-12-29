package com.autoqa.studio.project;

import com.autoqa.studio.common.CryptoService;
import com.autoqa.studio.common.TenantContext;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Service
public class ProjectService {

    public record ProjectDto(
            String id,
            String name,
            String description,
            String globalRules,
            String appType,
            boolean autoHealEnabled,
            BigDecimal autoPromoteThreshold,
            String defaultBrowser,
            int defaultTimeoutMs,
            Instant createdAt,
            Instant updatedAt
    ) {}

    public record SaveProjectRequest(
            @NotBlank String name,
            String description,
            String globalRules,
            String appType,
            Boolean autoHealEnabled,
            @DecimalMin("0.50") @DecimalMax("1.00") BigDecimal autoPromoteThreshold,
            String defaultBrowser,
            @Min(1000) Integer defaultTimeoutMs
    ) {}

    public record EnvironmentDto(
            String id,
            String projectId,
            String name,
            String baseUrl,
            String apiBaseUrl,
            String variablesJson,
            boolean isDefault,
            Instant createdAt
    ) {}

    public record SaveEnvironmentRequest(
            @NotBlank String name,
            @NotBlank String baseUrl,
            String apiBaseUrl,
            String variablesJson,
            Boolean isDefault
    ) {}

    public record SecretMetadataDto(
            String id,
            String projectId,
            String environmentId,
            String secretKey,
            String maskedValue,
            int keyVersion,
            Instant updatedAt
    ) {}

    public record SaveSecretRequest(
            @NotBlank String secretKey,
            @NotBlank String secretValue,
            String environmentId
    ) {}

    private final ProjectRepository projectRepository;
    private final EnvironmentRepository environmentRepository;
    private final EncryptedSecretRepository secretRepository;
    private final CryptoService cryptoService;

    public ProjectService(
            ProjectRepository projectRepository,
            EnvironmentRepository environmentRepository,
            EncryptedSecretRepository secretRepository,
            CryptoService cryptoService
    ) {
        this.projectRepository = projectRepository;
        this.environmentRepository = environmentRepository;
        this.secretRepository = secretRepository;
        this.cryptoService = cryptoService;
    }

    @Transactional(readOnly = true)
    public List<ProjectDto> listProjects() {
        String tenantId = TenantContext.requireTenantId();
        return projectRepository.findByTenantIdOrderByCreatedAtDesc(tenantId).stream()
                .map(ProjectService::toDto)
                .toList();
    }

    @Transactional
    public ProjectDto createProject(SaveProjectRequest req) {
        ProjectEntity entity = new ProjectEntity();
        entity.setTenantId(TenantContext.requireTenantId());
        applyProjectFields(entity, req);
        return toDto(projectRepository.save(entity));
    }

    @Transactional
    public ProjectDto updateProject(String projectId, SaveProjectRequest req) {
        ProjectEntity entity = requireProject(projectId);
        applyProjectFields(entity, req);
        return toDto(projectRepository.save(entity));
    }

    @Transactional
    public void deleteProject(String projectId) {
        ProjectEntity entity = requireProject(projectId);
        projectRepository.delete(entity);
    }

    @Transactional(readOnly = true)
    public List<EnvironmentDto> listEnvironments(String projectId) {
        requireProject(projectId);
        return environmentRepository.findByProjectIdOrderByNameAsc(projectId).stream()
                .map(ProjectService::toDto)
                .toList();
    }

    @Transactional
    public EnvironmentDto createEnvironment(String projectId, SaveEnvironmentRequest req) {
        requireProject(projectId);
        EnvironmentEntity entity = new EnvironmentEntity();
        entity.setProjectId(projectId);
        entity.setName(req.name().trim().toUpperCase());
        entity.setBaseUrl(req.baseUrl().trim());
        entity.setApiBaseUrl(req.apiBaseUrl() != null ? req.apiBaseUrl().trim() : null);
        entity.setVariablesJson(req.variablesJson());
        entity.setDefault(Boolean.TRUE.equals(req.isDefault()));
        return toDto(environmentRepository.save(entity));
    }

    @Transactional
    public void deleteEnvironment(String projectId, String envId) {
        requireProject(projectId);
        EnvironmentEntity env = environmentRepository.findByIdAndProjectId(envId, projectId)
                .orElseThrow(() -> new IllegalArgumentException("Environment not found: " + envId));
        environmentRepository.delete(env);
    }

    @Transactional(readOnly = true)
    public List<SecretMetadataDto> listSecrets(String projectId) {
        requireProject(projectId);
        String tenantId = TenantContext.requireTenantId();
        return secretRepository.findByProjectIdAndTenantIdOrderBySecretKeyAsc(projectId, tenantId).stream()
                .map(ProjectService::toDto)
                .toList();
    }

    @Transactional
    public SecretMetadataDto upsertSecret(String projectId, SaveSecretRequest req) {
        requireProject(projectId);
        String tenantId = TenantContext.requireTenantId();
        String key = req.secretKey().trim().toUpperCase();
        String envId = (req.environmentId() == null || req.environmentId().isBlank()) ? null : req.environmentId().trim();

        EncryptedSecretEntity entity = secretRepository
                .findByProjectIdAndEnvironmentIdAndSecretKeyAndTenantId(projectId, envId, key, tenantId)
                .orElseGet(() -> {
                    EncryptedSecretEntity created = new EncryptedSecretEntity();
                    created.setTenantId(tenantId);
                    created.setProjectId(projectId);
                    created.setEnvironmentId(envId);
                    created.setSecretKey(key);
                    return created;
                });

        CryptoService.EncryptedPayload encrypted = cryptoService.encrypt(req.secretValue());
        entity.setCiphertextB64(encrypted.ciphertextB64());
        entity.setIvB64(encrypted.ivB64());
        entity.setKeyVersion(entity.getKeyVersion() + (entity.getId() == null ? 0 : 1));
        return toDto(secretRepository.save(entity));
    }

    @Transactional
    public void deleteSecret(String projectId, String secretId) {
        requireProject(projectId);
        String tenantId = TenantContext.requireTenantId();
        EncryptedSecretEntity secret = secretRepository.findByIdAndProjectIdAndTenantId(secretId, projectId, tenantId)
                .orElseThrow(() -> new IllegalArgumentException("Secret not found: " + secretId));
        secretRepository.delete(secret);
    }

    public ProjectEntity requireProject(String projectId) {
        String tenantId = TenantContext.requireTenantId();
        return projectRepository.findByIdAndTenantId(projectId, tenantId)
                .orElseThrow(() -> new IllegalArgumentException("Project not found: " + projectId));
    }

    private static void applyProjectFields(ProjectEntity entity, SaveProjectRequest req) {
        entity.setName(req.name().trim());
        entity.setDescription(req.description());
        entity.setGlobalRules(req.globalRules());
        if (req.appType() != null && !req.appType().isBlank()) {
            entity.setAppType(req.appType().trim().toUpperCase());
        }
        if (req.autoHealEnabled() != null) {
            entity.setAutoHealEnabled(req.autoHealEnabled());
        }
        if (req.autoPromoteThreshold() != null) {
            entity.setAutoPromoteThreshold(req.autoPromoteThreshold());
        }
        if (req.defaultBrowser() != null && !req.defaultBrowser().isBlank()) {
            entity.setDefaultBrowser(req.defaultBrowser().trim().toUpperCase());
        }
        if (req.defaultTimeoutMs() != null) {
            entity.setDefaultTimeoutMs(req.defaultTimeoutMs());
        }
    }

    private static ProjectDto toDto(ProjectEntity e) {
        return new ProjectDto(
                e.getId(), e.getName(), e.getDescription(), e.getGlobalRules(),
                e.getAppType(), e.isAutoHealEnabled(), e.getAutoPromoteThreshold(),
                e.getDefaultBrowser(), e.getDefaultTimeoutMs(), e.getCreatedAt(), e.getUpdatedAt()
        );
    }

    private static EnvironmentDto toDto(EnvironmentEntity e) {
        return new EnvironmentDto(
                e.getId(), e.getProjectId(), e.getName(), e.getBaseUrl(),
                e.getApiBaseUrl(), e.getVariablesJson(), e.isDefault(), e.getCreatedAt()
        );
    }

    private static SecretMetadataDto toDto(EncryptedSecretEntity e) {
        return new SecretMetadataDto(
                e.getId(), e.getProjectId(), e.getEnvironmentId(), e.getSecretKey(),
                "••••••••••••", e.getKeyVersion(), e.getUpdatedAt()
        );
    }
}
