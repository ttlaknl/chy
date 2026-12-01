package com.longcare.domain;

import jakarta.persistence.*;
import java.time.Instant;

/**
 * IF-08 G 端单向数据输出批次（含 ETL 字段级授权过滤与脱敏快照，不含任何政府端写入操作）。
 */
@Entity
@Table(name = "gov_export_batch")
public class GovExportBatch {
    @Id
    private String id;
    @Column(nullable = false)
    private String tenantId;
    @Column(nullable = false, unique = true)
    private String batchNo;
    @Column(nullable = false)
    private String receiver;
    @Column(columnDefinition = "TEXT", nullable = false)
    private String authorizedFieldsJson;
    @Column(columnDefinition = "TEXT")
    private String payloadSnapshotJson;
    private Integer recordCount = 0;
    private String status = "EXPORTED"; // PENDING, EXPORTED, CONFIRMED
    private Instant exportedAt = Instant.now();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getBatchNo() { return batchNo; }
    public void setBatchNo(String batchNo) { this.batchNo = batchNo; }
    public String getReceiver() { return receiver; }
    public void setReceiver(String receiver) { this.receiver = receiver; }
    public String getAuthorizedFieldsJson() { return authorizedFieldsJson; }
    public void setAuthorizedFieldsJson(String authorizedFieldsJson) { this.authorizedFieldsJson = authorizedFieldsJson; }
    public String getPayloadSnapshotJson() { return payloadSnapshotJson; }
    public void setPayloadSnapshotJson(String payloadSnapshotJson) { this.payloadSnapshotJson = payloadSnapshotJson; }
    public Integer getRecordCount() { return recordCount; }
    public void setRecordCount(Integer recordCount) { this.recordCount = recordCount; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Instant getExportedAt() { return exportedAt; }
    public void setExportedAt(Instant exportedAt) { this.exportedAt = exportedAt; }
}
