package com.longcare.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * 执行期快照冻结明细表 (FR-28 / AC-25)：
 * 冗余存储执行当刻的项目编码、名称、SOP 清单 JSON、单价与 city_policy 版本号，永不随规则修改而变动。
 */
@Entity
@Table(name = "work_order_item")
public class WorkOrderItem {
    @Id
    private String id;
    @Column(nullable = false)
    private String tenantId;
    @Column(nullable = false)
    private String workOrderId;
    @Column(nullable = false)
    private String itemCode;
    @Column(nullable = false)
    private String itemName;
    @Column(columnDefinition = "TEXT", nullable = false)
    private String sopSnapshotJson;
    @Column(nullable = false)
    private BigDecimal unitPrice;
    @Column(nullable = false)
    private String policyVersion;
    private Boolean requiresDoctorOrder = false;
    @Column(columnDefinition = "TEXT")
    private String clinicalIndication;
    private String doctorOrderRef;
    private Instant frozenAt = Instant.now();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getWorkOrderId() { return workOrderId; }
    public void setWorkOrderId(String workOrderId) { this.workOrderId = workOrderId; }
    public String getItemCode() { return itemCode; }
    public void setItemCode(String itemCode) { this.itemCode = itemCode; }
    public String getItemName() { return itemName; }
    public void setItemName(String itemName) { this.itemName = itemName; }
    public String getSopSnapshotJson() { return sopSnapshotJson; }
    public void setSopSnapshotJson(String sopSnapshotJson) { this.sopSnapshotJson = sopSnapshotJson; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }
    public String getPolicyVersion() { return policyVersion; }
    public void setPolicyVersion(String policyVersion) { this.policyVersion = policyVersion; }
    public Boolean getRequiresDoctorOrder() { return requiresDoctorOrder; }
    public void setRequiresDoctorOrder(Boolean requiresDoctorOrder) { this.requiresDoctorOrder = requiresDoctorOrder; }
    public String getClinicalIndication() { return clinicalIndication; }
    public void setClinicalIndication(String clinicalIndication) { this.clinicalIndication = clinicalIndication; }
    public String getDoctorOrderRef() { return doctorOrderRef; }
    public void setDoctorOrderRef(String doctorOrderRef) { this.doctorOrderRef = doctorOrderRef; }
    public Instant getFrozenAt() { return frozenAt; }
    public void setFrozenAt(Instant frozenAt) { this.frozenAt = frozenAt; }
}
