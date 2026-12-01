package com.longcare.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "channel")
public class Channel {
    @Id
    private String id;
    @Column(nullable = false)
    private String tenantId;
    @Column(nullable = false)
    private String name;
    @Column(nullable = false)
    private String channelType; // 机构渠道, 个人推广, 内部渠道
    private String attributionRule = "FIRST_TOUCH";
    private BigDecimal commissionRate = BigDecimal.valueOf(0.08);
    private String status = "ACTIVE";

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getChannelType() { return channelType; }
    public void setChannelType(String channelType) { this.channelType = channelType; }
    public String getAttributionRule() { return attributionRule; }
    public void setAttributionRule(String attributionRule) { this.attributionRule = attributionRule; }
    public BigDecimal getCommissionRate() { return commissionRate; }
    public void setCommissionRate(BigDecimal commissionRate) { this.commissionRate = commissionRate; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
