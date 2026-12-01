package com.longcare.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "sys_user_account")
public class SysUserAccount {
    @Id
    private String id;
    @Column(nullable = false)
    private String tenantId;
    @Column(nullable = false)
    private String orgId;
    @Column(nullable = false)
    private String siteId;
    @Column(nullable = false, unique = true)
    private String userId;
    @Column(nullable = false)
    private String role; // HQ_ADMIN, SITE_MANAGER, CAREGIVER, FAMILY, QC_AUDITOR
    @Column(nullable = false)
    private String tabLabel;
    @Column(nullable = false)
    private String displayName;
    @Column(nullable = false)
    private String shortLabel;
    @Column(nullable = false)
    private String defaultRoute;
    private String linkedStaffId;
    private String linkedCustomerId;
    private Integer sortOrder = 1;
    private String status = "ACTIVE";

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getOrgId() { return orgId; }
    public void setOrgId(String orgId) { this.orgId = orgId; }
    public String getSiteId() { return siteId; }
    public void setSiteId(String siteId) { this.siteId = siteId; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public String getTabLabel() { return tabLabel; }
    public void setTabLabel(String tabLabel) { this.tabLabel = tabLabel; }
    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }
    public String getShortLabel() { return shortLabel; }
    public void setShortLabel(String shortLabel) { this.shortLabel = shortLabel; }
    public String getDefaultRoute() { return defaultRoute; }
    public void setDefaultRoute(String defaultRoute) { this.defaultRoute = defaultRoute; }
    public String getLinkedStaffId() { return linkedStaffId; }
    public void setLinkedStaffId(String linkedStaffId) { this.linkedStaffId = linkedStaffId; }
    public String getLinkedCustomerId() { return linkedCustomerId; }
    public void setLinkedCustomerId(String linkedCustomerId) { this.linkedCustomerId = linkedCustomerId; }
    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
