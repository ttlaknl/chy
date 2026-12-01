package com.longcare.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "staff_score_history")
public class StaffScoreHistory {
    @Id
    private String id;
    @Column(nullable = false)
    private String tenantId;
    @Column(nullable = false)
    private String staffId;
    private BigDecimal dutyScore;
    private BigDecimal evalScore;
    private BigDecimal satisfactionScore;
    private BigDecimal complaintScore;
    private BigDecimal certTrainScore;
    private BigDecimal volumeScore;
    private BigDecimal compositeScore;
    private String ratingLevel;
    private String vetoHit = "NONE";
    private Instant calculatedAt = Instant.now();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getStaffId() { return staffId; }
    public void setStaffId(String staffId) { this.staffId = staffId; }
    public BigDecimal getDutyScore() { return dutyScore; }
    public void setDutyScore(BigDecimal dutyScore) { this.dutyScore = dutyScore; }
    public BigDecimal getEvalScore() { return evalScore; }
    public void setEvalScore(BigDecimal evalScore) { this.evalScore = evalScore; }
    public BigDecimal getSatisfactionScore() { return satisfactionScore; }
    public void setSatisfactionScore(BigDecimal satisfactionScore) { this.satisfactionScore = satisfactionScore; }
    public BigDecimal getComplaintScore() { return complaintScore; }
    public void setComplaintScore(BigDecimal complaintScore) { this.complaintScore = complaintScore; }
    public BigDecimal getCertTrainScore() { return certTrainScore; }
    public void setCertTrainScore(BigDecimal certTrainScore) { this.certTrainScore = certTrainScore; }
    public BigDecimal getVolumeScore() { return volumeScore; }
    public void setVolumeScore(BigDecimal volumeScore) { this.volumeScore = volumeScore; }
    public BigDecimal getCompositeScore() { return compositeScore; }
    public void setCompositeScore(BigDecimal compositeScore) { this.compositeScore = compositeScore; }
    public String getRatingLevel() { return ratingLevel; }
    public void setRatingLevel(String ratingLevel) { this.ratingLevel = ratingLevel; }
    public String getVetoHit() { return vetoHit; }
    public void setVetoHit(String vetoHit) { this.vetoHit = vetoHit; }
    public Instant getCalculatedAt() { return calculatedAt; }
    public void setCalculatedAt(Instant calculatedAt) { this.calculatedAt = calculatedAt; }
}
