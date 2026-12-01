package com.longcare.common;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class TenantInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String tenantId = headerOrDefault(request, "X-Tenant-Id", "T001");
        String orgId = headerOrDefault(request, "X-Org-Id", "O001");
        String siteId = headerOrDefault(request, "X-Site-Id", "ALL");
        String userId = headerOrDefault(request, "X-User-Id", "admin");
        String role = headerOrDefault(request, "X-User-Role", "HQ_ADMIN");
        TenantContext.set(new TenantContext.TenantInfo(tenantId, orgId, siteId, userId, role));
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        TenantContext.clear();
    }

    private String headerOrDefault(HttpServletRequest request, String name, String fallback) {
        String v = request.getHeader(name);
        return (v == null || v.isBlank()) ? fallback : v.trim();
    }
}
