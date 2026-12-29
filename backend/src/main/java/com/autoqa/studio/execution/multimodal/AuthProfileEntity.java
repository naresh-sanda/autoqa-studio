package com.autoqa.studio.execution.multimodal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "auth_profiles")
public class AuthProfileEntity {

    @Id
    @Column(length = 36, nullable = false)
    private String id;

    @Column(name = "tenant_id", length = 36, nullable = false)
    private String tenantId;

    @Column(name = "project_id", length = 36, nullable = false)
    private String projectId;

    @Column(name = "environment_id", length = 36)
    private String environmentId;

    @Column(length = 120, nullable = false)
    private String name;

    @Column(name = "role_label", length = 64, nullable = false)
    private String roleLabel = "STANDARD_USER";

    @Column(name = "storage_state_cipher_b64", columnDefinition = "LONGTEXT")
    private String storageStateCipherB64;

    @Column(name = "storage_state_iv_b64", length = 64)
    private String storageStateIvB64;

    @Column(name = "totp_secret_key", length = 120)
    private String totpSecretKey;

    @Column(name = "expires_at")
    private Instant expiresAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    void onCreate() {
        if (id == null) id = UUID.randomUUID().toString();
        updatedAt = Instant.now();
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getProjectId() { return projectId; }
    public void setProjectId(String projectId) { this.projectId = projectId; }
    public String getEnvironmentId() { return environmentId; }
    public void setEnvironmentId(String environmentId) { this.environmentId = environmentId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getRoleLabel() { return roleLabel; }
    public void setRoleLabel(String roleLabel) { this.roleLabel = roleLabel; }
    public String getStorageStateCipherB64() { return storageStateCipherB64; }
    public void setStorageStateCipherB64(String storageStateCipherB64) { this.storageStateCipherB64 = storageStateCipherB64; }
    public String getStorageStateIvB64() { return storageStateIvB64; }
    public void setStorageStateIvB64(String storageStateIvB64) { this.storageStateIvB64 = storageStateIvB64; }
    public String getTotpSecretKey() { return totpSecretKey; }
    public void setTotpSecretKey(String totpSecretKey) { this.totpSecretKey = totpSecretKey; }
    public Instant getExpiresAt() { return expiresAt; }
    public void setExpiresAt(Instant expiresAt) { this.expiresAt = expiresAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
