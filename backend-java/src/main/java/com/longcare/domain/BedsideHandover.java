package com.longcare.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "bedside_handover")
public class BedsideHandover {
    @Id
    private String id;
    @Column(nullable = false)
    private String tenantId;
    @Column(nullable = false)
    private String accompanyOrderId;
    @Column(nullable = false)
    private String fromStaffId;
    private String fromStaffName;
    @Column(nullable = false)
    private String toStaffId;
    private String toStaffName;
    @Column(columnDefinition = "TEXT", nullable = false)
    private String vitalsNote;
    @Column(columnDefinition = "TEXT", nullable = false)
    private String riskNote;
    @Column(columnDefinition = "TEXT", nullable = false)
    private String belongingsNote;
    private Boolean fromConfirmed = false;
    private Boolean toConfirmed = false;
    @Column(nullable = false)
    private String status = "PENDING"; // PENDING, CONFIRMED
    private Instant confirmedAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getAccompanyOrderId() { return accompanyOrderId; }
    public void setAccompanyOrderId(String accompanyOrderId) { this.accompanyOrderId = accompanyOrderId; }
    public String getFromStaffId() { return fromStaffId; }
    public void setFromStaffId(String fromStaffId) { this.fromStaffId = fromStaffId; }
    public String getFromStaffName() { return fromStaffName; }
    public void setFromStaffName(String fromStaffName) { this.fromStaffName = fromStaffName; }
    public String getToStaffId() { return toStaffId; }
    public void setToStaffId(String toStaffId) { this.toStaffId = toStaffId; }
    public String getToStaffName() { return toStaffName; }
    public void setToStaffName(String toStaffName) { this.toStaffName = toStaffName; }
    public String getVitalsNote() { return vitalsNote; }
    public void setVitalsNote(String vitalsNote) { this.vitalsNote = vitalsNote; }
    public String getRiskNote() { return riskNote; }
    public void setRiskNote(String riskNote) { this.riskNote = riskNote; }
    public String getBelongingsNote() { return belongingsNote; }
    public void setBelongingsNote(String belongingsNote) { this.belongingsNote = belongingsNote; }
    public Boolean getFromConfirmed() { return fromConfirmed; }
    public void setFromConfirmed(Boolean fromConfirmed) { this.fromConfirmed = fromConfirmed; }
    public Boolean getToConfirmed() { return toConfirmed; }
    public void setToConfirmed(Boolean toConfirmed) { this.toConfirmed = toConfirmed; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Instant getConfirmedAt() { return confirmedAt; }
    public void setConfirmedAt(Instant confirmedAt) { this.confirmedAt = confirmedAt; }
}
