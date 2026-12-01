package com.longcare.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "commission_rule")
public class CommissionRule {
    @Id
    private String id;
    @Column(nullable = false)
    private String tenantId;
    @Column(nullable = false)
    private String name;
    @Column(nullable = false)
    private String baseType; // NON_FUND_MARGIN, SELF_PAY_MARGIN, INPATIENT_MARGIN (MEDICARE forbidden)
    @Column(nullable = false)
    private BigDecimal rate;
    private String qualityDeductionRule;
    private String status = "ACTIVE";

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getBaseType() { return baseType; }
    public void setBaseType(String baseType) { this.baseType = baseType; }
    public BigDecimal getRate() { return rate; }
    public void setRate(BigDecimal rate) { this.rate = rate; }
    public String getQualityDeductionRule() { return qualityDeductionRule; }
    public void setQualityDeductionRule(String qualityDeductionRule) { this.qualityDeductionRule = qualityDeductionRule; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
