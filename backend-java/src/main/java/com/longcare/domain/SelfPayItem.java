package com.longcare.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "self_pay_item")
public class SelfPayItem {
    @Id
    private String id;
    @Column(nullable = false)
    private String tenantId;
    @Column(nullable = false, unique = true)
    private String itemCode; // HQ-xxx or SITE-{siteCode}-xxx
    @Column(nullable = false)
    private String scope; // HQ, SITE
    @Column(nullable = false)
    private String siteCode;
    private String siteName;
    @Column(nullable = false)
    private String name;
    @Column(nullable = false)
    private BigDecimal price;
    private BigDecimal minPrice = BigDecimal.ZERO;
    private BigDecimal maxPrice = BigDecimal.valueOf(99999);
    @Column(nullable = false)
    private String category;
    private String publicityChannel = "BOTH"; // OFFLINE, ONLINE, BOTH
    private String status = "ACTIVE";

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getItemCode() { return itemCode; }
    public void setItemCode(String itemCode) { this.itemCode = itemCode; }
    public String getScope() { return scope; }
    public void setScope(String scope) { this.scope = scope; }
    public String getSiteCode() { return siteCode; }
    public void setSiteCode(String siteCode) { this.siteCode = siteCode; }
    public String getSiteName() { return siteName; }
    public void setSiteName(String siteName) { this.siteName = siteName; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
    public BigDecimal getMinPrice() { return minPrice; }
    public void setMinPrice(BigDecimal minPrice) { this.minPrice = minPrice; }
    public BigDecimal getMaxPrice() { return maxPrice; }
    public void setMaxPrice(BigDecimal maxPrice) { this.maxPrice = maxPrice; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getPublicityChannel() { return publicityChannel; }
    public void setPublicityChannel(String publicityChannel) { this.publicityChannel = publicityChannel; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
