package com.longcare.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "staff")
public class Staff {
    @Id
    private String id;
    @Column(nullable = false)
    private String tenantId;
    @Column(nullable = false)
    private String orgId;
    @Column(nullable = false)
    private String siteId;
    @Column(nullable = false)
    private String name;
    private String phoneEncrypted;
    private String phoneMasked;
    @Column(nullable = false)
    private String roleType; // CAREGIVER, ASSESSOR, STATION_MANAGER, HQ_ADMIN, QC_AUDITOR, FINANCE
    private BigDecimal ratingScore = BigDecimal.valueOf(90.00);
    private String ratingLevel = "A"; // A, B, C, D
    private Integer monthlyOrders = 0;
    private BigDecimal monthlyHours = BigDecimal.ZERO;
    private String dispatchStatus = "ELIGIBLE"; // ELIGIBLE, PAUSED, RESIGNED
    private Double homeLat;
    private Double homeLng;
    private Instant createdAt = Instant.now();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getOrgId() { return orgId; }
    public void setOrgId(String orgId) { this.orgId = orgId; }
    public String getSiteId() { return siteId; }
    public void setSiteId(String siteId) { this.siteId = siteId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getPhoneEncrypted() { return phoneEncrypted; }
    public void setPhoneEncrypted(String phoneEncrypted) { this.phoneEncrypted = phoneEncrypted; }
    public String getPhoneMasked() { return phoneMasked; }
    public void setPhoneMasked(String phoneMasked) { this.phoneMasked = phoneMasked; }
    public String getRoleType() { return roleType; }
    public void setRoleType(String roleType) { this.roleType = roleType; }
    public BigDecimal getRatingScore() { return ratingScore; }
    public void setRatingScore(BigDecimal ratingScore) { this.ratingScore = ratingScore; }
    public String getRatingLevel() { return ratingLevel; }
    public void setRatingLevel(String ratingLevel) { this.ratingLevel = ratingLevel; }
    public Integer getMonthlyOrders() { return monthlyOrders; }
    public void setMonthlyOrders(Integer monthlyOrders) { this.monthlyOrders = monthlyOrders; }
    public BigDecimal getMonthlyHours() { return monthlyHours; }
    public void setMonthlyHours(BigDecimal monthlyHours) { this.monthlyHours = monthlyHours; }
    public String getDispatchStatus() { return dispatchStatus; }
    public void setDispatchStatus(String dispatchStatus) { this.dispatchStatus = dispatchStatus; }
    public Double getHomeLat() { return homeLat; }
    public void setHomeLat(Double homeLat) { this.homeLat = homeLat; }
    public Double getHomeLng() { return homeLng; }
    public void setHomeLng(Double homeLng) { this.homeLng = homeLng; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
