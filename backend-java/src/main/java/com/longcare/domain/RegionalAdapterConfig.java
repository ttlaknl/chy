package com.longcare.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "regional_adapter_config")
public class RegionalAdapterConfig {
    @Id
    private String id;
    @Column(nullable = false, unique = true)
    private String adapterKey;
    @Column(nullable = false)
    private String cityCode;
    @Column(nullable = false)
    private String cityName;
    @Column(nullable = false)
    private String protocol;
    private String endpointUrl;
    private String status = "ACTIVE";

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getAdapterKey() { return adapterKey; }
    public void setAdapterKey(String adapterKey) { this.adapterKey = adapterKey; }
    public String getCityCode() { return cityCode; }
    public void setCityCode(String cityCode) { this.cityCode = cityCode; }
    public String getCityName() { return cityName; }
    public void setCityName(String cityName) { this.cityName = cityName; }
    public String getProtocol() { return protocol; }
    public void setProtocol(String protocol) { this.protocol = protocol; }
    public String getEndpointUrl() { return endpointUrl; }
    public void setEndpointUrl(String endpointUrl) { this.endpointUrl = endpointUrl; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
