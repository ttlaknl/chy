package com.longcare.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "evidence_file")
public class EvidenceFile {
    @Id
    private String id;
    @Column(nullable = false)
    private String tenantId;
    @Column(nullable = false)
    private String workOrderId;
    @Column(nullable = false)
    private String evidenceType; // CHECKIN_PHOTO, WATERMARK_PHOTO, PAPER_QR_RECEIPT, OFFLINE_EVENT
    private Double lat;
    private Double lng;
    private Long serverTimestamp;
    private Long monotonicClockMs;
    @Column(nullable = false)
    private String sm3Hash;
    private String prevSm3Hash;
    private Boolean clockAnomaly = false;
    private String beaconMac; // P1 蓝牙信标预留扩展字段（可空，本期不采集）
    private Instant createdAt = Instant.now();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getWorkOrderId() { return workOrderId; }
    public void setWorkOrderId(String workOrderId) { this.workOrderId = workOrderId; }
    public String getEvidenceType() { return evidenceType; }
    public void setEvidenceType(String evidenceType) { this.evidenceType = evidenceType; }
    public Double getLat() { return lat; }
    public void setLat(Double lat) { this.lat = lat; }
    public Double getLng() { return lng; }
    public void setLng(Double lng) { this.lng = lng; }
    public Long getServerTimestamp() { return serverTimestamp; }
    public void setServerTimestamp(Long serverTimestamp) { this.serverTimestamp = serverTimestamp; }
    public Long getMonotonicClockMs() { return monotonicClockMs; }
    public void setMonotonicClockMs(Long monotonicClockMs) { this.monotonicClockMs = monotonicClockMs; }
    public String getSm3Hash() { return sm3Hash; }
    public void setSm3Hash(String sm3Hash) { this.sm3Hash = sm3Hash; }
    public String getPrevSm3Hash() { return prevSm3Hash; }
    public void setPrevSm3Hash(String prevSm3Hash) { this.prevSm3Hash = prevSm3Hash; }
    public Boolean getClockAnomaly() { return clockAnomaly; }
    public void setClockAnomaly(Boolean clockAnomaly) { this.clockAnomaly = clockAnomaly; }
    public String getBeaconMac() { return beaconMac; }
    public void setBeaconMac(String beaconMac) { this.beaconMac = beaconMac; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
