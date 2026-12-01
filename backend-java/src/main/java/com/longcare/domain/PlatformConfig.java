package com.longcare.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "platform_config")
public class PlatformConfig {
    @Id
    private String id;
    @Column(nullable = false, unique = true)
    private String paramKey;
    @Column(nullable = false)
    private String paramName;
    @Column(nullable = false)
    private String paramValue;
    @Column(nullable = false)
    private String scope;
    private String status = "ACTIVE";

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getParamKey() { return paramKey; }
    public void setParamKey(String paramKey) { this.paramKey = paramKey; }
    public String getParamName() { return paramName; }
    public void setParamName(String paramName) { this.paramName = paramName; }
    public String getParamValue() { return paramValue; }
    public void setParamValue(String paramValue) { this.paramValue = paramValue; }
    public String getScope() { return scope; }
    public void setScope(String scope) { this.scope = scope; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
