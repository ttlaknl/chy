package com.longcare.domain;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "catalog_mapping")
public class CatalogMapping {
    @Id
    private String id;
    @Column(nullable = false)
    private String tenantId;
    @Column(nullable = false)
    private String cityCode;
    @Column(nullable = false)
    private String cityName;
    @Column(nullable = false)
    private String legacyCode;
    @Column(nullable = false)
    private String legacyName;
    @Column(nullable = false)
    private String nationalCode;
    @Column(nullable = false)
    private String nationalName;
    private LocalDate effectiveDate = LocalDate.now();
    private String status = "ACTIVE";

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getCityCode() { return cityCode; }
    public void setCityCode(String cityCode) { this.cityCode = cityCode; }
    public String getCityName() { return cityName; }
    public void setCityName(String cityName) { this.cityName = cityName; }
    public String getLegacyCode() { return legacyCode; }
    public void setLegacyCode(String legacyCode) { this.legacyCode = legacyCode; }
    public String getLegacyName() { return legacyName; }
    public void setLegacyName(String legacyName) { this.legacyName = legacyName; }
    public String getNationalCode() { return nationalCode; }
    public void setNationalCode(String nationalCode) { this.nationalCode = nationalCode; }
    public String getNationalName() { return nationalName; }
    public void setNationalName(String nationalName) { this.nationalName = nationalName; }
    public LocalDate getEffectiveDate() { return effectiveDate; }
    public void setEffectiveDate(LocalDate effectiveDate) { this.effectiveDate = effectiveDate; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
