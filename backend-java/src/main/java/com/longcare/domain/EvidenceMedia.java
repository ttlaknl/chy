package com.longcare.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "evidence_media")
public class EvidenceMedia {
    @Id
    private String id;
    @Column(nullable = false)
    private String tenantId;
    @Column(nullable = false)
    private String evidenceFileId;
    @Column(nullable = false)
    private String bucketPrefix;
    @Column(nullable = false)
    private String objectKey;
    @Column(nullable = false)
    private String mediaCategory; // PERFORMANCE_EVIDENCE (15年=5475天), VIDEO_MONITOR (90天可配)
    private Integer retentionDays = 5475;
    private Instant createdAt = Instant.now();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getEvidenceFileId() { return evidenceFileId; }
    public void setEvidenceFileId(String evidenceFileId) { this.evidenceFileId = evidenceFileId; }
    public String getBucketPrefix() { return bucketPrefix; }
    public void setBucketPrefix(String bucketPrefix) { this.bucketPrefix = bucketPrefix; }
    public String getObjectKey() { return objectKey; }
    public void setObjectKey(String objectKey) { this.objectKey = objectKey; }
    public String getMediaCategory() { return mediaCategory; }
    public void setMediaCategory(String mediaCategory) { this.mediaCategory = mediaCategory; }
    public Integer getRetentionDays() { return retentionDays; }
    public void setRetentionDays(Integer retentionDays) { this.retentionDays = retentionDays; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
