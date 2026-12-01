package com.longcare.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "care_plan")
public class CarePlan {
    @Id
    private String id;
    @Column(nullable = false)
    private String tenantId;
    @Column(nullable = false)
    private String orgId;
    @Column(nullable = false)
    private String siteId;
    @Column(nullable = false)
    private String customerId;
    private String customerName;
    private String assessmentId;
    @Column(columnDefinition = "TEXT", nullable = false)
    private String itemsJson; // JSON array of catalog codes
    private Integer weeklyFrequency = 4;
    @Column(columnDefinition = "TEXT")
    private String clinicalIndication;
    private String doctorOrderRef;
    @Column(nullable = false)
    private String signStatus = "DRAFT"; // DRAFT, PENDING_FAMILY, THREE_PARTY_SIGNED
    @Column(nullable = false)
    private String status = "DRAFT"; // DRAFT, ACTIVE, TERMINATED
    private Instant createdAt = Instant.now();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getOrgId() { return orgId; }
    public void setOrgId(String orgId) { this.orgId = orgId; }
    public String getSiteId() { return siteId; }
    public void setSiteId(String siteId) { this.siteId = siteId; }
    public String getCustomerId() { return customerId; }
    public void setCustomerId(String customerId) { this.customerId = customerId; }
    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }
    public String getAssessmentId() { return assessmentId; }
    public void setAssessmentId(String assessmentId) { this.assessmentId = assessmentId; }
    public String getItemsJson() { return itemsJson; }
    public void setItemsJson(String itemsJson) { this.itemsJson = itemsJson; }
    public Integer getWeeklyFrequency() { return weeklyFrequency; }
    public void setWeeklyFrequency(Integer weeklyFrequency) { this.weeklyFrequency = weeklyFrequency; }
    public String getClinicalIndication() { return clinicalIndication; }
    public void setClinicalIndication(String clinicalIndication) { this.clinicalIndication = clinicalIndication; }
    public String getDoctorOrderRef() { return doctorOrderRef; }
    public void setDoctorOrderRef(String doctorOrderRef) { this.doctorOrderRef = doctorOrderRef; }
    public String getSignStatus() { return signStatus; }
    public void setSignStatus(String signStatus) { this.signStatus = signStatus; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
