package com.longcare.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "channel_visit_log")
public class ChannelVisitLog {
    @Id
    private String id;
    @Column(nullable = false)
    private String tenantId;
    @Column(nullable = false)
    private String materialId;
    @Column(nullable = false)
    private String shortCode;
    @Column(nullable = false)
    private String visitorKey;
    @Column(nullable = false)
    private String touchType; // QR_SCAN, SHORT_LINK
    private Boolean isNewVisitor = true;
    private String convertedLeadId;
    private Instant visitedAt = Instant.now();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getMaterialId() { return materialId; }
    public void setMaterialId(String materialId) { this.materialId = materialId; }
    public String getShortCode() { return shortCode; }
    public void setShortCode(String shortCode) { this.shortCode = shortCode; }
    public String getVisitorKey() { return visitorKey; }
    public void setVisitorKey(String visitorKey) { this.visitorKey = visitorKey; }
    public String getTouchType() { return touchType; }
    public void setTouchType(String touchType) { this.touchType = touchType; }
    public Boolean getIsNewVisitor() { return isNewVisitor; }
    public void setIsNewVisitor(Boolean isNewVisitor) { this.isNewVisitor = isNewVisitor; }
    public String getConvertedLeadId() { return convertedLeadId; }
    public void setConvertedLeadId(String convertedLeadId) { this.convertedLeadId = convertedLeadId; }
    public Instant getVisitedAt() { return visitedAt; }
    public void setVisitedAt(Instant visitedAt) { this.visitedAt = visitedAt; }
}
