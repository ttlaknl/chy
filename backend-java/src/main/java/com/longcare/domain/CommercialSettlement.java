package com.longcare.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * 物理双账套之商业/自费/院前院中/加盟商二次结算账 (FR-29)。
 */
@Entity
@Table(name = "commercial_settlement")
public class CommercialSettlement {
    @Id
    private String id;
    @Column(nullable = false)
    private String tenantId;
    @Column(nullable = false, unique = true)
    private String batchNo;
    @Column(nullable = false)
    private String billingMonth;
    @Column(nullable = false)
    private BigDecimal totalAmount = BigDecimal.ZERO;
    @Column(nullable = false)
    private BigDecimal distributableMargin = BigDecimal.ZERO;
    @Column(nullable = false)
    private String status = "PENDING"; // PENDING, CONFIRMED, SETTLED
    private Instant createdAt = Instant.now();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getBatchNo() { return batchNo; }
    public void setBatchNo(String batchNo) { this.batchNo = batchNo; }
    public String getBillingMonth() { return billingMonth; }
    public void setBillingMonth(String billingMonth) { this.billingMonth = billingMonth; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }
    public BigDecimal getDistributableMargin() { return distributableMargin; }
    public void setDistributableMargin(BigDecimal distributableMargin) { this.distributableMargin = distributableMargin; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
