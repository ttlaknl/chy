package com.longcare.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * 清分指令与 3.8 过渡期线下台账实体 (AC-24)：
 * SaaS 仅输出指令与明细，不沉淀资金池、不自动放款；预留 IF-12/IF-13 字段。
 */
@Entity
@Table(name = "clearing_instruction")
public class ClearingInstruction {
    @Id
    private String id;
    @Column(nullable = false)
    private String tenantId;
    @Column(nullable = false, unique = true)
    private String instructionNo;
    @Column(nullable = false)
    private String payeeName;
    @Column(nullable = false)
    private BigDecimal amount;
    @Column(nullable = false)
    private String channelType = "OFFLINE_TRANSITION"; // OFFLINE_TRANSITION, IF13_BANK_RESERVED
    @Column(nullable = false)
    private String taxChannelType = "OFFLINE_TAX";    // OFFLINE_TAX, IF12_TAX_RESERVED
    private String bankReceiptNo;
    private String operatorId;
    private String reviewerId;
    private String taxProofNo;
    private String remark;
    @Column(nullable = false)
    private String status = "PENDING"; // PENDING, GENERATED, OFFLINE_EXECUTED, FINANCE_CONFIRMED, RECONCILED
    private Instant createdAt = Instant.now();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getInstructionNo() { return instructionNo; }
    public void setInstructionNo(String instructionNo) { this.instructionNo = instructionNo; }
    public String getPayeeName() { return payeeName; }
    public void setPayeeName(String payeeName) { this.payeeName = payeeName; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public String getChannelType() { return channelType; }
    public void setChannelType(String channelType) { this.channelType = channelType; }
    public String getTaxChannelType() { return taxChannelType; }
    public void setTaxChannelType(String taxChannelType) { this.taxChannelType = taxChannelType; }
    public String getBankReceiptNo() { return bankReceiptNo; }
    public void setBankReceiptNo(String bankReceiptNo) { this.bankReceiptNo = bankReceiptNo; }
    public String getOperatorId() { return operatorId; }
    public void setOperatorId(String operatorId) { this.operatorId = operatorId; }
    public String getReviewerId() { return reviewerId; }
    public void setReviewerId(String reviewerId) { this.reviewerId = reviewerId; }
    public String getTaxProofNo() { return taxProofNo; }
    public void setTaxProofNo(String taxProofNo) { this.taxProofNo = taxProofNo; }
    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
