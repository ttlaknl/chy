package com.longcare.domain;

import jakarta.persistence.*;
import java.time.Instant;

/**
 * P1 IoT 感知设备预留表 (FR-22 / AC-18)：本期仅保留 DDL 扩展点，不开发采集与硬件联调逻辑。
 */
@Entity
@Table(name = "iot_event")
public class IotEvent {
    @Id
    private String id;
    @Column(nullable = false)
    private String tenantId;
    @Column(nullable = false)
    private String deviceType;
    private String beaconMac;
    private String workOrderId;
    @Column(columnDefinition = "TEXT")
    private String rawPayload;
    private Instant receivedAt = Instant.now();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getDeviceType() { return deviceType; }
    public void setDeviceType(String deviceType) { this.deviceType = deviceType; }
    public String getBeaconMac() { return beaconMac; }
    public void setBeaconMac(String beaconMac) { this.beaconMac = beaconMac; }
    public String getWorkOrderId() { return workOrderId; }
    public void setWorkOrderId(String workOrderId) { this.workOrderId = workOrderId; }
    public String getRawPayload() { return rawPayload; }
    public void setRawPayload(String rawPayload) { this.rawPayload = rawPayload; }
    public Instant getReceivedAt() { return receivedAt; }
    public void setReceivedAt(Instant receivedAt) { this.receivedAt = receivedAt; }
}
