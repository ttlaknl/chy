package com.longcare.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "api_gateway_endpoint")
public class ApiGatewayEndpoint {
    @Id
    private String id;
    @Column(nullable = false)
    private String interfaceCode;
    @Column(nullable = false)
    private String name;
    @Column(nullable = false)
    private String protocol;
    private String adapterType;
    private Long todayCalls = 0L;
    private String successRate = "100%";
    private String status = "ONLINE";

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getInterfaceCode() { return interfaceCode; }
    public void setInterfaceCode(String interfaceCode) { this.interfaceCode = interfaceCode; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getProtocol() { return protocol; }
    public void setProtocol(String protocol) { this.protocol = protocol; }
    public String getAdapterType() { return adapterType; }
    public void setAdapterType(String adapterType) { this.adapterType = adapterType; }
    public Long getTodayCalls() { return todayCalls; }
    public void setTodayCalls(Long todayCalls) { this.todayCalls = todayCalls; }
    public String getSuccessRate() { return successRate; }
    public void setSuccessRate(String successRate) { this.successRate = successRate; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
