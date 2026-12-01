package com.longcare.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "exception_record")
public class ExceptionRecord {
    @Id
    private String id;
    @Column(nullable = false)
    private String tenantId;
    @Column(nullable = false, unique = true)
    private String code;
    private String workOrderId;
    @Column(nullable = false)
    private String exceptionType;
    @Column(nullable = false)
    private String reporterName;
    @Column(nullable = false)
    private String customerName;
    @Column(columnDefinition = "TEXT", nullable = false)
    private String detail;
    @Column(columnDefinition = "TEXT")
    private String measure;
    private String status = "OPEN"; // OPEN, IN_PROGRESS, RESOLVED
    private Instant createdAt = Instant.now();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getWorkOrderId() { return workOrderId; }
    public void setWorkOrderId(String workOrderId) { this.workOrderId = workOrderId; }
    public String getExceptionType() { return exceptionType; }
    public void setExceptionType(String exceptionType) { this.exceptionType = exceptionType; }
    public String getReporterName() { return reporterName; }
    public void setReporterName(String reporterName) { this.reporterName = reporterName; }
    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }
    public String getDetail() { return detail; }
    public void setDetail(String detail) { this.detail = detail; }
    public String getMeasure() { return measure; }
    public void setMeasure(String measure) { this.measure = measure; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
