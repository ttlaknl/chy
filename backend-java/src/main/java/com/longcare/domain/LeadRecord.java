package com.longcare.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "lead_record")
public class LeadRecord {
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
    @Column(nullable = false)
    private String phoneEncrypted;
    @Column(nullable = false)
    private String phoneMasked;
    private String idNoHash;
    @Column(nullable = false)
    private String sourceType; // PROMO_QR, SHORT_LINK, COMMUNITY, INPATIENT_CONVERSION, SELF_PAY
    private String sourceMaterialId;
    private String touchType;
    private String channelId;
    private String promoterId;
    private Boolean commissionEligible = true;
    private Instant attributionExpireAt;
    private String stage = "NEW"; // NEW, QUALIFIED, ASSESSING, CONTRACTED, INVALID
    private String remark;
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
    public String getIdNoHash() { return idNoHash; }
    public void setIdNoHash(String idNoHash) { this.idNoHash = idNoHash; }
    public String getSourceType() { return sourceType; }
    public void setSourceType(String sourceType) { this.sourceType = sourceType; }
    public String getSourceMaterialId() { return sourceMaterialId; }
    public void setSourceMaterialId(String sourceMaterialId) { this.sourceMaterialId = sourceMaterialId; }
    public String getTouchType() { return touchType; }
    public void setTouchType(String touchType) { this.touchType = touchType; }
    public String getChannelId() { return channelId; }
    public void setChannelId(String channelId) { this.channelId = channelId; }
    public String getPromoterId() { return promoterId; }
    public void setPromoterId(String promoterId) { this.promoterId = promoterId; }
    public Boolean getCommissionEligible() { return commissionEligible; }
    public void setCommissionEligible(Boolean commissionEligible) { this.commissionEligible = commissionEligible; }
    public Instant getAttributionExpireAt() { return attributionExpireAt; }
    public void setAttributionExpireAt(Instant attributionExpireAt) { this.attributionExpireAt = attributionExpireAt; }
    public String getStage() { return stage; }
    public void setStage(String stage) { this.stage = stage; }
    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
