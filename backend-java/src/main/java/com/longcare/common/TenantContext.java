package com.longcare.common;

public class TenantContext {
    private static final ThreadLocal<TenantInfo> HOLDER = new ThreadLocal<>();

    public static void set(TenantInfo info) {
        HOLDER.set(info);
    }

    public static TenantInfo get() {
        TenantInfo info = HOLDER.get();
        if (info == null) {
            return new TenantInfo("T001", "O001", "ALL", "admin", "HQ_ADMIN");
        }
        return info;
    }

    public static void clear() {
        HOLDER.remove();
    }

    public record TenantInfo(
            String tenantId,
            String orgId,
            String siteId,
            String userId,
            String role
    ) {
        public boolean isPlatformOrHq() {
            return "PLATFORM_ADMIN".equalsIgnoreCase(role) || "HQ_ADMIN".equalsIgnoreCase(role)
                    || "QC_AUDITOR".equalsIgnoreCase(role) || "FINANCE".equalsIgnoreCase(role);
        }
    }
}
