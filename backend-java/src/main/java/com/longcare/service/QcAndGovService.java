package com.longcare.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.longcare.common.BusinessException;
import com.longcare.common.GmCryptoService;
import com.longcare.common.TenantContext;
import com.longcare.domain.*;
import com.longcare.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;

@Service
public class QcAndGovService {
    private final QcRuleRepository qcRuleRepo;
    private final QualityEvaluationRepository evalRepo;
    private final QcAlertRepository alertRepo;
    private final GovExportBatchRepository govBatchRepo;
    private final WorkOrderRepository workOrderRepo;
    private final StaffAndCertService staffService;
    private final AuditService auditService;
    private final GmCryptoService gmCryptoService;
    private final ObjectMapper objectMapper;

    public QcAndGovService(QcRuleRepository qcRuleRepo,
                           QualityEvaluationRepository evalRepo,
                           QcAlertRepository alertRepo,
                           GovExportBatchRepository govBatchRepo,
                           WorkOrderRepository workOrderRepo,
                           StaffAndCertService staffService,
                           AuditService auditService,
                           GmCryptoService gmCryptoService,
                           ObjectMapper objectMapper) {
        this.qcRuleRepo = qcRuleRepo;
        this.evalRepo = evalRepo;
        this.alertRepo = alertRepo;
        this.govBatchRepo = govBatchRepo;
        this.workOrderRepo = workOrderRepo;
        this.staffService = staffService;
        this.auditService = auditService;
        this.gmCryptoService = gmCryptoService;
        this.objectMapper = objectMapper;
    }

    public List<QcRule> listRules() {
        return qcRuleRepo.findByTenantId(TenantContext.get().tenantId());
    }

    public QcRule saveRule(QcRule req) {
        if (req.getId() == null) req.setId("QR-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        req.setTenantId(TenantContext.get().tenantId());
        return qcRuleRepo.save(req);
    }

    public List<QualityEvaluation> listEvaluations() {
        return evalRepo.findByTenantId(TenantContext.get().tenantId());
    }

    @Transactional
    public QualityEvaluation evaluateQuality(QualityEvaluation req) {
        if (req.getId() == null) req.setId("QA-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        req.setTenantId(TenantContext.get().tenantId());
        String veto = req.getVetoHit() == null ? "NONE" : req.getVetoHit();
        req.setVetoHit(veto);

        boolean scorePass = req.getCatAScore().compareTo(BigDecimal.valueOf(60)) >= 0
                && req.getCatBScore().compareTo(BigDecimal.valueOf(60)) >= 0
                && req.getCatCScore().compareTo(BigDecimal.valueOf(60)) >= 0;
        boolean passed = scorePass && "NONE".equalsIgnoreCase(veto);
        req.setResult(passed ? "PASSED" : "FAILED");
        QualityEvaluation saved = evalRepo.save(req);

        if (!passed) {
            QcAlert alert = new QcAlert();
            alert.setId("AL-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
            alert.setTenantId(req.getTenantId());
            alert.setAlertType("NONE".equalsIgnoreCase(veto) ? "质量评价不达标(<60%)" : "触及一票否决红线:" + veto);
            alert.setTargetRef("工单 " + req.getWorkOrderId() + " / 人员 " + req.getStaffId());
            alert.setSource("内部质控评价");
            alert.setStatus("OPEN");
            alertRepo.save(alert);
        }

        if (req.getStaffId() != null) {
            staffService.applyEvaluationAndRecalculate(req.getStaffId(), saved, 92.0, 90.0);
        }
        return saved;
    }

    public List<QcAlert> listAlerts() {
        return alertRepo.findByTenantIdOrderByCreatedAtDesc(TenantContext.get().tenantId());
    }

    public QcAlert dispatchAlert(String alertId, String taskType, String handlerName) {
        QcAlert alert = alertRepo.findById(alertId)
                .orElseThrow(() -> new BusinessException("NOT_FOUND", "预警记录不存在"));
        alert.setDispatchedTaskType(taskType == null ? "INVESTIGATE" : taskType);
        alert.setHandlerName(handlerName == null ? "质控专员" : handlerName);
        alert.setStatus("DISPATCHED");
        QcAlert saved = alertRepo.save(alert);
        auditService.log(alert.getTenantId(), TenantContext.get().userId(),
                "QC_ALERT", "DISPATCH", "Dispatched alert " + alertId + " as " + saved.getDispatchedTaskType(), "SUCCESS");
        return saved;
    }

    public List<GovExportBatch> listGovBatches() {
        return govBatchRepo.findByTenantIdOrderByExportedAtDesc(TenantContext.get().tenantId());
    }

    /**
     * IF-08 G端单向数据输出 (AC-16)：仅执行字段级授权过滤与脱敏导出，严禁开放任何政府端逆向写入操作接口。
     */
    @Transactional
    public GovExportBatch exportGovUnidirectional(String receiver, List<String> authorizedFields) {
        String tenantId = TenantContext.get().tenantId();
        List<String> fields = (authorizedFields == null || authorizedFields.isEmpty())
                ? List.of("orderNo", "fundingType", "status", "durationMinutes", "geofencePassed", "maskedCustomer")
                : authorizedFields;

        List<WorkOrder> orders = workOrderRepo.findByTenantId(tenantId);
        List<Map<String, Object>> filteredRows = new ArrayList<>();
        for (WorkOrder wo : orders) {
            Map<String, Object> row = new LinkedHashMap<>();
            if (fields.contains("orderNo")) row.put("orderNo", wo.getOrderNo());
            if (fields.contains("fundingType")) row.put("fundingType", wo.getFundingType());
            if (fields.contains("status")) row.put("status", wo.getStatus());
            if (fields.contains("durationMinutes")) row.put("durationMinutes", wo.getDurationMinutes());
            if (fields.contains("geofencePassed")) row.put("geofencePassed", wo.getGeofencePassed());
            if (fields.contains("maskedCustomer")) {
                String n = wo.getCustomerName() == null ? "*" : wo.getCustomerName().charAt(0) + "**";
                row.put("maskedCustomer", n);
            }
            if (fields.contains("sm3Digest")) {
                row.put("sm3Digest", gmCryptoService.sm3Hex(wo.getId() + ":" + wo.getOrderNo()));
            }
            filteredRows.add(row);
        }

        try {
            String fieldsJson = objectMapper.writeValueAsString(fields);
            String payloadJson = objectMapper.writeValueAsString(filteredRows);
            GovExportBatch batch = new GovExportBatch();
            batch.setId("GD-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
            batch.setTenantId(tenantId);
            batch.setBatchNo("GOV-" + System.currentTimeMillis() % 1000000);
            batch.setReceiver(receiver == null ? "医保监管平台(单向)" : receiver);
            batch.setAuthorizedFieldsJson(fieldsJson);
            batch.setPayloadSnapshotJson(payloadJson);
            batch.setRecordCount(filteredRows.size());
            batch.setStatus("EXPORTED");
            GovExportBatch saved = govBatchRepo.save(batch);

            auditService.logApiMessage(tenantId, "IF-08", "OUTBOUND", saved.getReceiver(), payloadJson, "SENT");
            return saved;
        } catch (Exception e) {
            throw new IllegalStateException("Failed to serialize IF-08 payload", e);
        }
    }
}
