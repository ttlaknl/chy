package com.longcare.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "qc_alert")
public class QcAlert {
    @Id
    private String id;
    @Column(nullable = false)
    private String tenantId;
    @Column(nullable = false)
    private String alertType;
    @Column(nullable = false)
    private String targetRef;
    @Column(nullable = false)
    private String source;
    private String dispatchedTaskType; // INVESTIGATE, REASSIGN, RECTIFY, FREEZE_CHANNEL
    private String handlerName;
    private String status = "OPEN"; // OPEN, DISPATCHED, CLOSED
    private Instant createdAt = Instant.now();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getAlertType() { return alertType; }
    public void setAlertType(String alertType) { this.alertType = alertType; }
    public String getTargetRef() { return targetRef; }
    public void setTargetRef(String targetRef) { this.targetRef = targetRef; }
    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }
    public String getDispatchedTaskType() { return dispatchedTaskType; }
    public void setDispatchedTaskType(String dispatchedTaskType) { this.dispatchedTaskType = dispatchedTaskType; }
    public String getHandlerName() { return handlerName; }
    public void setHandlerName(String handlerName) { this.handlerName = handlerName; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
