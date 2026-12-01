package com.longcare.common;

import com.longcare.domain.SysUserAccount;
import com.longcare.repository.SysUserAccountRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class TenantInterceptor implements HandlerInterceptor {
    private final SysUserAccountRepository accountRepo;

    public TenantInterceptor(SysUserAccountRepository accountRepo) {
        this.accountRepo = accountRepo;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String tenantId = request.getHeader("X-Tenant-Id");
        String orgId = request.getHeader("X-Org-Id");
        String siteId = request.getHeader("X-Site-Id");
        String userId = request.getHeader("X-User-Id");
        String role = request.getHeader("X-User-Role");

        if (isBlank(tenantId) || isBlank(userId) || isBlank(role)) {
            SysUserAccount acc = accountRepo.findFirstByRoleAndStatusOrderBySortOrderAsc("HQ_ADMIN", "ACTIVE")
                    .orElse(null);
            if (acc != null) {
                if (isBlank(tenantId)) tenantId = acc.getTenantId();
                if (isBlank(orgId)) orgId = acc.getOrgId();
                if (isBlank(siteId)) siteId = acc.getSiteId();
                if (isBlank(userId)) userId = acc.getUserId();
                if (isBlank(role)) role = acc.getRole();
            }
        }
        TenantContext.set(new TenantContext.TenantInfo(tenantId, orgId, siteId, userId, role));
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        TenantContext.clear();
    }

    private boolean isBlank(String v) {
        return v == null || v.isBlank();
    }
}
