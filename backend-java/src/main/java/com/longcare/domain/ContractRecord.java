package com.longcare.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "contract_record")
public class ContractRecord {
    @Id
    private String id;
    @Column(nullable = false)
    private String tenantId;
    @Column(nullable = false)
    private String customerId;
    private String customerName;
    @Column(nullable = false)
    private String contractType;
    @Column(nullable = false)
    private String signTrack; // ELECTRONIC, PAPER_QR, DUAL_TRACK
    private String sm3Digest;
    private String paperQrCode;
    private String status = "ACTIVE";
    private Instant signedAt = Instant.now();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getCustomerId() { return customerId; }
    public void setCustomerId(String customerId) { this.customerId = customerId; }
    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }
    public String getContractType() { return contractType; }
    public void setContractType(String contractType) { this.contractType = contractType; }
    public String getSignTrack() { return signTrack; }
    public void setSignTrack(String signTrack) { this.signTrack = signTrack; }
    public String getSm3Digest() { return sm3Digest; }
    public void setSm3Digest(String sm3Digest) { this.sm3Digest = sm3Digest; }
    public String getPaperQrCode() { return paperQrCode; }
    public void setPaperQrCode(String paperQrCode) { this.paperQrCode = paperQrCode; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Instant getSignedAt() { return signedAt; }
    public void setSignedAt(Instant signedAt) { this.signedAt = signedAt; }
}
