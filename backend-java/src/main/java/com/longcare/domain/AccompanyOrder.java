package com.longcare.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "accompany_order")
public class AccompanyOrder {
    @Id
    private String id;
    @Column(nullable = false)
    private String tenantId;
    @Column(nullable = false)
    private String orgId;
    @Column(nullable = false)
    private String siteId;
    @Column(nullable = false, unique = true)
    private String orderNo;
    @Column(nullable = false)
    private String customerId;
    @Column(nullable = false)
    private String customerName;
    @Column(nullable = false)
    private String orderType; // PRE_ACCOMPANY, INPATIENT_BEDSIDE
    @Column(nullable = false)
    private String billingMode; // PER_VISIT, PER_DAY_SHIFT
    @Column(nullable = false)
    private String fundingType = "COMMERCIAL"; // 严禁进入医保账
    @Column(nullable = false)
    private String hospitalWard;
    private Integer daysOrVisits = 1;
    @Column(nullable = false)
    private BigDecimal amount;
    private LocalDate expectedDischargeDate;
    private Boolean conversionTriggered = false;
    private String activeStaffId;
    @Column(nullable = false)
    private String status = "PENDING"; // PENDING, IN_PROGRESS, DISCHARGED_READY, COMPLETED
    private Instant createdAt = Instant.now();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getOrgId() { return orgId; }
    public void setOrgId(String orgId) { this.orgId = orgId; }
    public String getSiteId() { return siteId; }
    public void setSiteId(String siteId) { this.siteId = siteId; }
    public String getOrderNo() { return orderNo; }
    public void setOrderNo(String orderNo) { this.orderNo = orderNo; }
    public String getCustomerId() { return customerId; }
    public void setCustomerId(String customerId) { this.customerId = customerId; }
    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }
    public String getOrderType() { return orderType; }
    public void setOrderType(String orderType) { this.orderType = orderType; }
    public String getBillingMode() { return billingMode; }
    public void setBillingMode(String billingMode) { this.billingMode = billingMode; }
    public String getFundingType() { return fundingType; }
    public void setFundingType(String fundingType) { this.fundingType = fundingType; }
    public String getHospitalWard() { return hospitalWard; }
    public void setHospitalWard(String hospitalWard) { this.hospitalWard = hospitalWard; }
    public Integer getDaysOrVisits() { return daysOrVisits; }
    public void setDaysOrVisits(Integer daysOrVisits) { this.daysOrVisits = daysOrVisits; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public LocalDate getExpectedDischargeDate() { return expectedDischargeDate; }
    public void setExpectedDischargeDate(LocalDate expectedDischargeDate) { this.expectedDischargeDate = expectedDischargeDate; }
    public Boolean getConversionTriggered() { return conversionTriggered; }
    public void setConversionTriggered(Boolean conversionTriggered) { this.conversionTriggered = conversionTriggered; }
    public String getActiveStaffId() { return activeStaffId; }
    public void setActiveStaffId(String activeStaffId) { this.activeStaffId = activeStaffId; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
