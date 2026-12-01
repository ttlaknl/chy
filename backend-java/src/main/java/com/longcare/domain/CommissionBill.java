package com.longcare.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "commission_bill")
public class CommissionBill {
    @Id
    private String id;
    @Column(nullable = false)
    private String tenantId;
    @Column(nullable = false, unique = true)
    private String billNo;
    @Column(nullable = false)
    private String billingMonth;
    @Column(nullable = false)
    private String channelId;
    @Column(nullable = false)
    private String promoterId;
    @Column(nullable = false)
    private String promoterName;
    @Column(nullable = false)
    private String sourceCommercialSettlementId;
    @Column(nullable = false)
    private BigDecimal distributableMargin;
    @Column(nullable = false)
    private BigDecimal commissionRate;
    private BigDecimal qualityDeduction = BigDecimal.ZERO;
    @Column(nullable = false)
    private BigDecimal payableAmount;
    private String clearingInstructionId;
    private String status = "DRAFT"; // DRAFT, CONFIRMED, CLEARED
    private Instant createdAt = Instant.now();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getBillNo() { return billNo; }
    public void setBillNo(String billNo) { this.billNo = billNo; }
    public String getBillingMonth() { return billingMonth; }
    public void setBillingMonth(String billingMonth) { this.billingMonth = billingMonth; }
    public String getChannelId() { return channelId; }
    public void setChannelId(String channelId) { this.channelId = channelId; }
    public String getPromoterId() { return promoterId; }
    public void setPromoterId(String promoterId) { this.promoterId = promoterId; }
    public String getPromoterName() { return promoterName; }
    public void setPromoterName(String promoterName) { this.promoterName = promoterName; }
    public String getSourceCommercialSettlementId() { return sourceCommercialSettlementId; }
    public void setSourceCommercialSettlementId(String sourceCommercialSettlementId) { this.sourceCommercialSettlementId = sourceCommercialSettlementId; }
    public BigDecimal getDistributableMargin() { return distributableMargin; }
    public void setDistributableMargin(BigDecimal distributableMargin) { this.distributableMargin = distributableMargin; }
    public BigDecimal getCommissionRate() { return commissionRate; }
    public void setCommissionRate(BigDecimal commissionRate) { this.commissionRate = commissionRate; }
    public BigDecimal getQualityDeduction() { return qualityDeduction; }
    public void setQualityDeduction(BigDecimal qualityDeduction) { this.qualityDeduction = qualityDeduction; }
    public BigDecimal getPayableAmount() { return payableAmount; }
    public void setPayableAmount(BigDecimal payableAmount) { this.payableAmount = payableAmount; }
    public String getClearingInstructionId() { return clearingInstructionId; }
    public void setClearingInstructionId(String clearingInstructionId) { this.clearingInstructionId = clearingInstructionId; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
