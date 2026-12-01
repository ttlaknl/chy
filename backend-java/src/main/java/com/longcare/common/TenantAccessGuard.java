package com.longcare.common;

import com.longcare.service.AuditService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

@Component
public class TenantAccessGuard {
    private final AuditService auditService;

    public TenantAccessGuard(AuditService auditService) {
        this.auditService = auditService;
    }

    public void assertAccess(String recordTenantId, String recordOrgId, String recordSiteId) {
        TenantContext.TenantInfo ctx = TenantContext.get();
        if (recordTenantId != null && !ctx.tenantId().equals(recordTenantId)) {
            auditService.log(ctx.tenantId(), ctx.userId(), "TENANT_GUARD", "CROSS_TENANT_ACCESS",
                    "Blocked access to tenant=" + recordTenantId, "DENIED");
            throw new BusinessException("TENANT_ISOLATION_VIOLATION",
                    "越权访问：不可跨租户查询或操作数据", HttpStatus.FORBIDDEN);
        }
        if ("FRANCHISEE".equalsIgnoreCase(ctx.role()) && recordOrgId != null && !ctx.orgId().equals(recordOrgId)) {
            auditService.log(ctx.tenantId(), ctx.userId(), "TENANT_GUARD", "CROSS_ORG_ACCESS",
                    "Franchisee org=" + ctx.orgId() + " tried accessing org=" + recordOrgId, "DENIED");
            throw new BusinessException("TENANT_ISOLATION_VIOLATION",
                    "越权访问：加盟商仅可访问本辖区数据", HttpStatus.FORBIDDEN);
        }
        if (("SITE_MANAGER".equalsIgnoreCase(ctx.role()) || "SITE".equalsIgnoreCase(ctx.role()))
                && recordSiteId != null && !"ALL".equalsIgnoreCase(ctx.siteId())
                && !ctx.siteId().equals(recordSiteId)) {
            auditService.log(ctx.tenantId(), ctx.userId(), "TENANT_GUARD", "CROSS_SITE_ACCESS",
                    "Site=" + ctx.siteId() + " tried accessing site=" + recordSiteId, "DENIED");
            throw new BusinessException("TENANT_ISOLATION_VIOLATION",
                    "越权访问：服务站点仅可访问本站点数据", HttpStatus.FORBIDDEN);
        }
    }
}
