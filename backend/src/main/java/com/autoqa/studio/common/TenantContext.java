package com.autoqa.studio.common;

public final class TenantContext {

    public record Principal(String userId, String tenantId, String email, String role) {}

    private static final ThreadLocal<Principal> CURRENT = new ThreadLocal<>();

    private TenantContext() {}

    public static void set(Principal principal) {
        CURRENT.set(principal);
    }

    public static Principal get() {
        return CURRENT.get();
    }

    public static String requireTenantId() {
        Principal principal = CURRENT.get();
        if (principal == null || principal.tenantId() == null) {
            throw new IllegalStateException("Tenant context is not initialized");
        }
        return principal.tenantId();
    }

    public static String requireUserId() {
        Principal principal = CURRENT.get();
        if (principal == null || principal.userId() == null) {
            throw new IllegalStateException("User context is not initialized");
        }
        return principal.userId();
    }

    public static void clear() {
        CURRENT.remove();
    }
}
