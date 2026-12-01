package com.longcare.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "care_receiver")
public class CareReceiver {
    @Id
    private String id;
    @Column(nullable = false)
    private String tenantId;
    @Column(nullable = false)
    private String orgId;
    @Column(nullable = false)
    private String siteId;
    @Column(nullable = false)
    private String archiveNo;
    @Column(nullable = false)
    private String name;
    @Column(nullable = false)
    private String idNoEncrypted;
    @Column(nullable = false)
    private String idNoMasked;
    private String phoneEncrypted;
    private String phoneMasked;
    private String disabilityLevel = "中度";
    @Column(nullable = false)
    private String fundingType = "MEDICARE"; // MEDICARE, COMMERCIAL, SELF_PAY
    private String address;
    private Double lat;
    private Double lng;
    @Column(nullable = false)
    private String status = "ACTIVE"; // ACTIVE, HOSPITALIZED_PAUSED, TERMINATED
    private Instant createdAt = Instant.now();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getOrgId() { return orgId; }
    public void setOrgId(String orgId) { this.orgId = orgId; }
    public String getSiteId() { return siteId; }
    public void setSiteId(String siteId) { this.siteId = siteId; }
    public String getArchiveNo() { return archiveNo; }
    public void setArchiveNo(String archiveNo) { this.archiveNo = archiveNo; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getIdNoEncrypted() { return idNoEncrypted; }
    public void setIdNoEncrypted(String idNoEncrypted) { this.idNoEncrypted = idNoEncrypted; }
    public String getIdNoMasked() { return idNoMasked; }
    public void setIdNoMasked(String idNoMasked) { this.idNoMasked = idNoMasked; }
    public String getPhoneEncrypted() { return phoneEncrypted; }
    public void setPhoneEncrypted(String phoneEncrypted) { this.phoneEncrypted = phoneEncrypted; }
    public String getPhoneMasked() { return phoneMasked; }
    public void setPhoneMasked(String phoneMasked) { this.phoneMasked = phoneMasked; }
    public String getDisabilityLevel() { return disabilityLevel; }
    public void setDisabilityLevel(String disabilityLevel) { this.disabilityLevel = disabilityLevel; }
    public String getFundingType() { return fundingType; }
    public void setFundingType(String fundingType) { this.fundingType = fundingType; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public Double getLat() { return lat; }
    public void setLat(Double lat) { this.lat = lat; }
    public Double getLng() { return lng; }
    public void setLng(Double lng) { this.lng = lng; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
