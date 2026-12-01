package com.longcare.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "assessment")
public class Assessment {
    @Id
    private String id;
    @Column(nullable = false)
    private String tenantId;
    @Column(nullable = false)
    private String customerId;
    private String customerName;
    @Column(nullable = false)
    private String assessorId;
    private String assessorName;
    @Column(nullable = false)
    private String disabilityLevel;
    @Column(columnDefinition = "TEXT")
    private String scaleSummary;
    @Column(columnDefinition = "TEXT", nullable = false)
    private String serviceAdvice;
    @Column(nullable = false)
    private String status = "PENDING_REVIEW"; // PENDING_EVALUATION, PENDING_REVIEW, APPROVED, DELIVERED
    private Instant deliveredAt;
    private Instant createdAt = Instant.now();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getCustomerId() { return customerId; }
    public void setCustomerId(String customerId) { this.customerId = customerId; }
    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }
    public String getAssessorId() { return assessorId; }
    public void setAssessorId(String assessorId) { this.assessorId = assessorId; }
    public String getAssessorName() { return assessorName; }
    public void setAssessorName(String assessorName) { this.assessorName = assessorName; }
    public String getDisabilityLevel() { return disabilityLevel; }
    public void setDisabilityLevel(String disabilityLevel) { this.disabilityLevel = disabilityLevel; }
    public String getScaleSummary() { return scaleSummary; }
    public void setScaleSummary(String scaleSummary) { this.scaleSummary = scaleSummary; }
    public String getServiceAdvice() { return serviceAdvice; }
    public void setServiceAdvice(String serviceAdvice) { this.serviceAdvice = serviceAdvice; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Instant getDeliveredAt() { return deliveredAt; }
    public void setDeliveredAt(Instant deliveredAt) { this.deliveredAt = deliveredAt; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
