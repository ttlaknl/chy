package com.longcare.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "city_policy")
public class CityPolicy {
    @Id
    private String id;
    @Column(nullable = false)
    private String tenantId;
    @Column(nullable = false)
    private String cityCode;
    @Column(nullable = false)
    private String cityName;
    private BigDecimal payRatio = BigDecimal.valueOf(0.75);
    private BigDecimal monthlyCap = BigDecimal.valueOf(1200.00);
    private Integer weeklyFreqLimit = 4;
    private Integer archiveRetentionYears = 15; // 湖北 >= 15 年，与视频留存策略完全独立
    private Integer videoRetentionDays = 90;    // 默认 90 天可配置
    private Integer declarationCutoffDay = 5;
    private String attributionMode = "FIRST_TOUCH"; // FIRST_TOUCH or LAST_TOUCH
    private Integer attributionWindowDays = 30;
    private String defaultSignTrack = "PAPER_QR";
    @Column(columnDefinition = "TEXT")
    private String dutyWeightsJson = "{\"match\":0.2,\"sop\":0.2,\"duration\":0.2,\"trace\":0.15,\"evidence\":0.15,\"confirm\":0.1}";
    private String policyVersion = "v2026.12";
    private String status = "ACTIVE";

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getCityCode() { return cityCode; }
    public void setCityCode(String cityCode) { this.cityCode = cityCode; }
    public String getCityName() { return cityName; }
    public void setCityName(String cityName) { this.cityName = cityName; }
    public BigDecimal getPayRatio() { return payRatio; }
    public void setPayRatio(BigDecimal payRatio) { this.payRatio = payRatio; }
    public BigDecimal getMonthlyCap() { return monthlyCap; }
    public void setMonthlyCap(BigDecimal monthlyCap) { this.monthlyCap = monthlyCap; }
    public Integer getWeeklyFreqLimit() { return weeklyFreqLimit; }
    public void setWeeklyFreqLimit(Integer weeklyFreqLimit) { this.weeklyFreqLimit = weeklyFreqLimit; }
    public Integer getArchiveRetentionYears() { return archiveRetentionYears; }
    public void setArchiveRetentionYears(Integer archiveRetentionYears) { this.archiveRetentionYears = archiveRetentionYears; }
    public Integer getVideoRetentionDays() { return videoRetentionDays; }
    public void setVideoRetentionDays(Integer videoRetentionDays) { this.videoRetentionDays = videoRetentionDays; }
    public Integer getDeclarationCutoffDay() { return declarationCutoffDay; }
    public void setDeclarationCutoffDay(Integer declarationCutoffDay) { this.declarationCutoffDay = declarationCutoffDay; }
    public String getAttributionMode() { return attributionMode; }
    public void setAttributionMode(String attributionMode) { this.attributionMode = attributionMode; }
    public Integer getAttributionWindowDays() { return attributionWindowDays; }
    public void setAttributionWindowDays(Integer attributionWindowDays) { this.attributionWindowDays = attributionWindowDays; }
    public String getDefaultSignTrack() { return defaultSignTrack; }
    public void setDefaultSignTrack(String defaultSignTrack) { this.defaultSignTrack = defaultSignTrack; }
    public String getDutyWeightsJson() { return dutyWeightsJson; }
    public void setDutyWeightsJson(String dutyWeightsJson) { this.dutyWeightsJson = dutyWeightsJson; }
    public String getPolicyVersion() { return policyVersion; }
    public void setPolicyVersion(String policyVersion) { this.policyVersion = policyVersion; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
