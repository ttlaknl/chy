package com.longcare.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "work_order")
public class WorkOrder {
    @Id
    private String id;
    @Column(nullable = false)
    private String tenantId;
    @Column(nullable = false)
    private String orgId;
    @Column(nullable = false)
    private String siteId;
    @Column(nullable = false, unique = true)
    private String orderNo;
    private String planId;
    @Column(nullable = false)
    private String customerId;
    private String customerName;
    private String staffId;
    private String staffName;
    @Column(nullable = false)
    private String fundingType = "MEDICARE"; // MEDICARE, COMMERCIAL, SELF_PAY
    private Instant scheduledStart;
    private Instant scheduledEnd;
    private Instant checkInTime;
    private Instant checkOutTime;
    private Integer durationMinutes = 0;
    private Boolean geofencePassed = false;
    private String watermarkPhotoHash;
    @Column(columnDefinition = "TEXT")
    private String sopCompletedJson;
    @Column(columnDefinition = "TEXT")
    private String vitalsJson;
    private String signTrack; // ELECTRONIC, PAPER_QR
    private String signerId;
    private String paperQrCode;
    private String offlineSyncStatus = "NONE"; // NONE, PENDING_SYNC, VERIFIED, CLOCK_ANOMALY
    private BigDecimal dutyScore;
    @Column(columnDefinition = "TEXT")
    private String exceptionReason;
    @Column(nullable = false)
    private String status = "PENDING_DISPATCH"; // PENDING_DISPATCH, DISPATCHED, ACCEPTED, IN_PROGRESS, EXCEPTION_REVIEW, OFFLINE_PENDING_SYNC, SIGN_PENDING, QC_AUDITING, QC_RECTIFYING, PENDING_SETTLEMENT, SETTLEMENT_LOCKED, SETTLED, REJECTED, PAUSED_HOSPITAL
    private Instant createdAt = Instant.now();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getOrgId() { return orgId; }
    public void setOrgId(String orgId) { this.orgId = orgId; }
    public String getSiteId() { return siteId; }
    public void setSiteId(String siteId) { this.siteId = siteId; }
    public String getOrderNo() { return orderNo; }
    public void setOrderNo(String orderNo) { this.orderNo = orderNo; }
    public String getPlanId() { return planId; }
    public void setPlanId(String planId) { this.planId = planId; }
    public String getCustomerId() { return customerId; }
    public void setCustomerId(String customerId) { this.customerId = customerId; }
    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }
    public String getStaffId() { return staffId; }
    public void setStaffId(String staffId) { this.staffId = staffId; }
    public String getStaffName() { return staffName; }
    public void setStaffName(String staffName) { this.staffName = staffName; }
    public String getFundingType() { return fundingType; }
    public void setFundingType(String fundingType) { this.fundingType = fundingType; }
    public Instant getScheduledStart() { return scheduledStart; }
    public void setScheduledStart(Instant scheduledStart) { this.scheduledStart = scheduledStart; }
    public Instant getScheduledEnd() { return scheduledEnd; }
    public void setScheduledEnd(Instant scheduledEnd) { this.scheduledEnd = scheduledEnd; }
    public Instant getCheckInTime() { return checkInTime; }
    public void setCheckInTime(Instant checkInTime) { this.checkInTime = checkInTime; }
    public Instant getCheckOutTime() { return checkOutTime; }
    public void setCheckOutTime(Instant checkOutTime) { this.checkOutTime = checkOutTime; }
    public Integer getDurationMinutes() { return durationMinutes; }
    public void setDurationMinutes(Integer durationMinutes) { this.durationMinutes = durationMinutes; }
    public Boolean getGeofencePassed() { return geofencePassed; }
    public void setGeofencePassed(Boolean geofencePassed) { this.geofencePassed = geofencePassed; }
    public String getWatermarkPhotoHash() { return watermarkPhotoHash; }
    public void setWatermarkPhotoHash(String watermarkPhotoHash) { this.watermarkPhotoHash = watermarkPhotoHash; }
    public String getSopCompletedJson() { return sopCompletedJson; }
    public void setSopCompletedJson(String sopCompletedJson) { this.sopCompletedJson = sopCompletedJson; }
    public String getVitalsJson() { return vitalsJson; }
    public void setVitalsJson(String vitalsJson) { this.vitalsJson = vitalsJson; }
    public String getSignTrack() { return signTrack; }
    public void setSignTrack(String signTrack) { this.signTrack = signTrack; }
    public String getSignerId() { return signerId; }
    public void setSignerId(String signerId) { this.signerId = signerId; }
    public String getPaperQrCode() { return paperQrCode; }
    public void setPaperQrCode(String paperQrCode) { this.paperQrCode = paperQrCode; }
    public String getOfflineSyncStatus() { return offlineSyncStatus; }
    public void setOfflineSyncStatus(String offlineSyncStatus) { this.offlineSyncStatus = offlineSyncStatus; }
    public BigDecimal getDutyScore() { return dutyScore; }
    public void setDutyScore(BigDecimal dutyScore) { this.dutyScore = dutyScore; }
    public String getExceptionReason() { return exceptionReason; }
    public void setExceptionReason(String exceptionReason) { this.exceptionReason = exceptionReason; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
