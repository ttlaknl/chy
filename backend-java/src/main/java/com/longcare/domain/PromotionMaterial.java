package com.longcare.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "promotion_material")
public class PromotionMaterial {
    @Id
    private String materialId;
    @Column(nullable = false, unique = true)
    private String shortCode;
    @Column(nullable = false)
    private String tenantId;
    @Column(nullable = false)
    private String orgId;
    @Column(nullable = false)
    private String siteId;
    @Column(nullable = false)
    private String channelId;
    @Column(nullable = false)
    private String promoterId;
    @Column(nullable = false)
    private String promoterName;
    @Column(nullable = false)
    private String promoterRole; // CAREGIVER, SITE_STAFF, CHANNEL_PARTNER, ASSESSOR, MEDICARE_OFFICER, INSURED_SELF
    @Column(nullable = false)
    private String materialType; // MINIAPP_QR, H5_QR, SHORT_LINK
    @Column(nullable = false)
    private String landingScene; // 长护险资格评估申请, 院前陪诊预约, 居家自费护理体验
    private String targetUrl;
    @Column(nullable = false)
    private Boolean commissionEligible = true;
    private Long pvCount = 0L;
    private Long uvCount = 0L;
    @Column(nullable = false)
    private String status = "ACTIVE"; // ACTIVE, FROZEN
    private Instant createdAt = Instant.now();

    public String getMaterialId() { return materialId; }
    public void setMaterialId(String materialId) { this.materialId = materialId; }
    public String getShortCode() { return shortCode; }
    public void setShortCode(String shortCode) { this.shortCode = shortCode; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getOrgId() { return orgId; }
    public void setOrgId(String orgId) { this.orgId = orgId; }
    public String getSiteId() { return siteId; }
    public void setSiteId(String siteId) { this.siteId = siteId; }
    public String getChannelId() { return channelId; }
    public void setChannelId(String channelId) { this.channelId = channelId; }
    public String getPromoterId() { return promoterId; }
    public void setPromoterId(String promoterId) { this.promoterId = promoterId; }
    public String getPromoterName() { return promoterName; }
    public void setPromoterName(String promoterName) { this.promoterName = promoterName; }
    public String getPromoterRole() { return promoterRole; }
    public void setPromoterRole(String promoterRole) { this.promoterRole = promoterRole; }
    public String getMaterialType() { return materialType; }
    public void setMaterialType(String materialType) { this.materialType = materialType; }
    public String getLandingScene() { return landingScene; }
    public void setLandingScene(String landingScene) { this.landingScene = landingScene; }
    public String getTargetUrl() { return targetUrl; }
    public void setTargetUrl(String targetUrl) { this.targetUrl = targetUrl; }
    public Boolean getCommissionEligible() { return commissionEligible; }
    public void setCommissionEligible(Boolean commissionEligible) { this.commissionEligible = commissionEligible; }
    public Long getPvCount() { return pvCount; }
    public void setPvCount(Long pvCount) { this.pvCount = pvCount; }
    public Long getUvCount() { return uvCount; }
    public void setUvCount(Long uvCount) { this.uvCount = uvCount; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
