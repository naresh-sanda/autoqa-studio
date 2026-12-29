package com.autoqa.studio.identity;

import java.io.Serializable;
import java.util.Objects;

public class AppSettingId implements Serializable {

    private String tenantId;
    private String settingKey;

    public AppSettingId() {}

    public AppSettingId(String tenantId, String settingKey) {
        this.tenantId = tenantId;
        this.settingKey = settingKey;
    }

    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getSettingKey() { return settingKey; }
    public void setSettingKey(String settingKey) { this.settingKey = settingKey; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AppSettingId that)) return false;
        return Objects.equals(tenantId, that.tenantId) && Objects.equals(settingKey, that.settingKey);
    }

    @Override
    public int hashCode() {
        return Objects.hash(tenantId, settingKey);
    }
}
