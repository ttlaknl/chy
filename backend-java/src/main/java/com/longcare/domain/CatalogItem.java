package com.longcare.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "catalog_item")
public class CatalogItem {
    @Id
    private String id;
    @Column(nullable = false, unique = true)
    private String code;
    @Column(nullable = false)
    private String name;
    @Column(nullable = false)
    private String category;
    @Column(nullable = false)
    private String subCategory;
    @Column(columnDefinition = "TEXT", nullable = false)
    private String serviceContent;
    @Column(columnDefinition = "TEXT", nullable = false)
    private String sopJson;
    @Column(nullable = false)
    private BigDecimal referencePrice;
    private Integer minDurationMinutes = 20;
    private Boolean requiresDoctorOrder = false;
    @Column(nullable = false)
    private String catalogVersion;
    private String status = "ACTIVE";

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getSubCategory() { return subCategory; }
    public void setSubCategory(String subCategory) { this.subCategory = subCategory; }
    public String getServiceContent() { return serviceContent; }
    public void setServiceContent(String serviceContent) { this.serviceContent = serviceContent; }
    public String getSopJson() { return sopJson; }
    public void setSopJson(String sopJson) { this.sopJson = sopJson; }
    public BigDecimal getReferencePrice() { return referencePrice; }
    public void setReferencePrice(BigDecimal referencePrice) { this.referencePrice = referencePrice; }
    public Integer getMinDurationMinutes() { return minDurationMinutes; }
    public void setMinDurationMinutes(Integer minDurationMinutes) { this.minDurationMinutes = minDurationMinutes; }
    public Boolean getRequiresDoctorOrder() { return requiresDoctorOrder; }
    public void setRequiresDoctorOrder(Boolean requiresDoctorOrder) { this.requiresDoctorOrder = requiresDoctorOrder; }
    public String getCatalogVersion() { return catalogVersion; }
    public void setCatalogVersion(String catalogVersion) { this.catalogVersion = catalogVersion; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
