package com.longcare.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "staff_level_rule")
public class StaffLevelRule {
    @Id
    private String id;
    @Column(nullable = false)
    private String tenantId;
    @Column(nullable = false)
    private String cityCode;
    @Column(nullable = false)
    private String ruleName;
    private BigDecimal dutyWeight = BigDecimal.valueOf(0.30);
    private BigDecimal evalWeight = BigDecimal.valueOf(0.20);
    private BigDecimal satisfactionWeight = BigDecimal.valueOf(0.15);
    private BigDecimal complaintWeight = BigDecimal.valueOf(0.15);
    private BigDecimal certTrainWeight = BigDecimal.valueOf(0.10);
    private BigDecimal volumeWeight = BigDecimal.valueOf(0.10);
    private BigDecimal thresholdA = BigDecimal.valueOf(90.00);
    private BigDecimal thresholdB = BigDecimal.valueOf(80.00);
    private BigDecimal thresholdC = BigDecimal.valueOf(70.00);
    private String status = "ACTIVE";

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getCityCode() { return cityCode; }
    public void setCityCode(String cityCode) { this.cityCode = cityCode; }
    public String getRuleName() { return ruleName; }
    public void setRuleName(String ruleName) { this.ruleName = ruleName; }
    public BigDecimal getDutyWeight() { return dutyWeight; }
    public void setDutyWeight(BigDecimal dutyWeight) { this.dutyWeight = dutyWeight; }
    public BigDecimal getEvalWeight() { return evalWeight; }
    public void setEvalWeight(BigDecimal evalWeight) { this.evalWeight = evalWeight; }
    public BigDecimal getSatisfactionWeight() { return satisfactionWeight; }
    public void setSatisfactionWeight(BigDecimal satisfactionWeight) { this.satisfactionWeight = satisfactionWeight; }
    public BigDecimal getComplaintWeight() { return complaintWeight; }
    public void setComplaintWeight(BigDecimal complaintWeight) { this.complaintWeight = complaintWeight; }
    public BigDecimal getCertTrainWeight() { return certTrainWeight; }
    public void setCertTrainWeight(BigDecimal certTrainWeight) { this.certTrainWeight = certTrainWeight; }
    public BigDecimal getVolumeWeight() { return volumeWeight; }
    public void setVolumeWeight(BigDecimal volumeWeight) { this.volumeWeight = volumeWeight; }
    public BigDecimal getThresholdA() { return thresholdA; }
    public void setThresholdA(BigDecimal thresholdA) { this.thresholdA = thresholdA; }
    public BigDecimal getThresholdB() { return thresholdB; }
    public void setThresholdB(BigDecimal thresholdB) { this.thresholdB = thresholdB; }
    public BigDecimal getThresholdC() { return thresholdC; }
    public void setThresholdC(BigDecimal thresholdC) { this.thresholdC = thresholdC; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
