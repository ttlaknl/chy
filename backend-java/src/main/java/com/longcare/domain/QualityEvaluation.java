package com.longcare.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "quality_evaluation")
public class QualityEvaluation {
    @Id
    private String id;
    @Column(nullable = false)
    private String tenantId;
    @Column(nullable = false)
    private String workOrderId;
    @Column(nullable = false)
    private String staffId;
    private String customerName;
    @Column(nullable = false)
    private BigDecimal catAScore;
    @Column(nullable = false)
    private BigDecimal catBScore;
    @Column(nullable = false)
    private BigDecimal catCScore;
    private String vetoHit = "NONE"; // NONE, ABUSE_ELDERLY, UNCULTURED_OR_UNCERTIFIED_MEDICAL_CARE -> UNCERTIFIED_MEDICAL_CARE
    @Column(nullable = false)
    private String result; // PASSED, FAILED
    private Instant evaluatedAt = Instant.now();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getWorkOrderId() { return workOrderId; }
    public void setWorkOrderId(String workOrderId) { this.workOrderId = workOrderId; }
    public String getStaffId() { return staffId; }
    public void setStaffId(String staffId) { this.staffId = staffId; }
    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }
    public BigDecimal getCatAScore() { return catAScore; }
    public void setCatAScore(BigDecimal catAScore) { this.catAScore = catAScore; }
    public BigDecimal getCatBScore() { return catBScore; }
    public void setCatBScore(BigDecimal catBScore) { this.catBScore = catBScore; }
    public BigDecimal getCatCScore() { return catCScore; }
    public void setCatCScore(BigDecimal catCScore) { this.catCScore = catCScore; }
    public String getVetoHit() { return vetoHit; }
    public void setVetoHit(String vetoHit) { this.vetoHit = vetoHit; }
    public String getResult() { return result; }
    public void setResult(String result) { this.result = result; }
    public Instant getEvaluatedAt() { return evaluatedAt; }
    public void setEvaluatedAt(Instant evaluatedAt) { this.evaluatedAt = evaluatedAt; }
}
