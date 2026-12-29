package com.autoqa.studio.execution.multimodal;

import com.autoqa.studio.common.CryptoService;
import com.autoqa.studio.common.TenantContext;
import com.autoqa.studio.project.ProjectService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class MultiModalController {

    public record AuthProfileDto(
            String id,
            String projectId,
            String environmentId,
            String name,
            String roleLabel,
            boolean hasStorageState,
            String totpSecretKey,
            Instant updatedAt
    ) {}

    public record SaveAuthProfileRequest(
            @NotBlank String name,
            String roleLabel,
            String environmentId,
            String storageStateJson,
            String totpSecretKey
    ) {}

    private final ProjectService projectService;
    private final AuthProfileRepository authProfileRepository;
    private final CryptoService cryptoService;

    public MultiModalController(
            ProjectService projectService,
            AuthProfileRepository authProfileRepository,
            CryptoService cryptoService
    ) {
        this.projectService = projectService;
        this.authProfileRepository = authProfileRepository;
        this.cryptoService = cryptoService;
    }

    @GetMapping("/projects/{projectId}/auth-profiles")
    public List<AuthProfileDto> listAuthProfiles(@PathVariable String projectId) {
        projectService.requireProject(projectId);
        return authProfileRepository
                .findByProjectIdAndTenantIdOrderByNameAsc(projectId, TenantContext.requireTenantId())
                .stream()
                .map(e -> new AuthProfileDto(
                        e.getId(), e.getProjectId(), e.getEnvironmentId(), e.getName(),
                        e.getRoleLabel(), e.getStorageStateCipherB64() != null, e.getTotpSecretKey(), e.getUpdatedAt()
                ))
                .toList();
    }

    @PostMapping("/projects/{projectId}/auth-profiles")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'QA_ENGINEER')")
    public AuthProfileDto createAuthProfile(
            @PathVariable String projectId,
            @Valid @RequestBody SaveAuthProfileRequest req
    ) {
        projectService.requireProject(projectId);
        AuthProfileEntity entity = new AuthProfileEntity();
        entity.setTenantId(TenantContext.requireTenantId());
        entity.setProjectId(projectId);
        entity.setEnvironmentId(req.environmentId());
        entity.setName(req.name().trim());
        entity.setRoleLabel(req.roleLabel() != null && !req.roleLabel().isBlank() ? req.roleLabel().trim().toUpperCase() : "STANDARD_USER");
        entity.setTotpSecretKey(req.totpSecretKey());
        if (req.storageStateJson() != null && !req.storageStateJson().isBlank()) {
            var enc = cryptoService.encrypt(req.storageStateJson());
            entity.setStorageStateCipherB64(enc.ciphertextB64());
            entity.setStorageStateIvB64(enc.ivB64());
        }
        AuthProfileEntity saved = authProfileRepository.save(entity);
        return new AuthProfileDto(
                saved.getId(), saved.getProjectId(), saved.getEnvironmentId(), saved.getName(),
                saved.getRoleLabel(), saved.getStorageStateCipherB64() != null, saved.getTotpSecretKey(), saved.getUpdatedAt()
        );
    }
}
