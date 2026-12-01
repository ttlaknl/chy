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
    private final PromoAndLeadService promoService;
    private final AuditService auditService;
    private final GmCryptoService gmCryptoService;
    private final ObjectMapper objectMapper;

    public QcAndGovService(QcRuleRepository qcRuleRepo,
                           QualityEvaluationRepository evalRepo,
                           QcAlertRepository alertRepo,
                           GovExportBatchRepository govBatchRepo,
                           WorkOrderRepository workOrderRepo,
                           StaffAndCertService staffService,
                           PromoAndLeadService promoService,
                           AuditService auditService,
                           GmCryptoService gmCryptoService,
                           ObjectMapper objectMapper) {
        this.qcRuleRepo = qcRuleRepo;
        this.evalRepo = evalRepo;
        this.alertRepo = alertRepo;
        this.govBatchRepo = govBatchRepo;
        this.workOrderRepo = workOrderRepo;
        this.staffService = staffService;
        this.promoService = promoService;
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
            staffService.recalculateFromDb(req.getStaffId(), saved);
        }
        return saved;
    }

    public List<QcAlert> listAlerts() {
        return alertRepo.findByTenantIdOrderByCreatedAtDesc(TenantContext.get().tenantId());
    }

    @Transactional
    public List<QcAlert> sampleWorkOrders(int count) {
        String tenantId = TenantContext.get().tenantId();
        List<WorkOrder> orders = workOrderRepo.findByTenantId(tenantId);
        List<QcAlert> sampled = new ArrayList<>();
        int limit = Math.min(Math.max(1, count), orders.size());
        for (int i = 0; i < limit; i++) {
            WorkOrder wo = orders.get(i);
            QcAlert al = new QcAlert();
            al.setId("AL-SMP-" + UUID.randomUUID().toString().substring(0, 5).toUpperCase());
            al.setTenantId(tenantId);
            al.setAlertType("质控抽检复核");
            al.setTargetRef(wo.getOrderNo() + " · " + wo.getCustomerName());
            al.setSource("内部质控抽检");
            al.setStatus("OPEN");
            sampled.add(alertRepo.save(al));
        }
        return sampled;
    }

    @Transactional
    public QcAlert dispatchAlert(String alertId, String taskType, String handlerName, String targetMaterialId) {
        QcAlert alert = alertRepo.findById(alertId)
                .orElseThrow(() -> new BusinessException("NOT_FOUND", "预警记录不存在"));
        String type = taskType == null ? "INVESTIGATE" : taskType;
        alert.setDispatchedTaskType(type);
        alert.setHandlerName(handlerName == null ? "质控专员" : handlerName);
        alert.setStatus("DISPATCHED");
        if ("FREEZE_CHANNEL".equalsIgnoreCase(type) && targetMaterialId != null && !targetMaterialId.isBlank()) {
            promoService.freezeMaterial(targetMaterialId);
        }
        QcAlert saved = alertRepo.save(alert);
        auditService.log(alert.getTenantId(), TenantContext.get().userId(),
                "QC_ALERT", "DISPATCH", "Dispatched alert " + alertId + " as " + saved.getDispatchedTaskType(), "SUCCESS");
        return saved;
    }

    public String exportAuditReportCsv() {
        String tenantId = TenantContext.get().tenantId();
        StringBuilder sb = new StringBuilder("\uFEFF");
        sb.append("类别,编号,目标/工单,详情/得分,结论/状态\n");
        for (QualityEvaluation e : evalRepo.findByTenantId(tenantId)) {
            sb.append(String.format("质量评价,%s,%s,A:%s%% B:%s%% C:%s%% Veto:%s,%s\n",
                    e.getId(), e.getWorkOrderId(), e.getCatAScore(), e.getCatBScore(), e.getCatCScore(), e.getVetoHit(), e.getResult()));
        }
        for (QcAlert a : alertRepo.findByTenantIdOrderByCreatedAtDesc(tenantId)) {
            sb.append(String.format("质控预警,%s,%s,%s,%s\n",
                    a.getId(), a.getTargetRef().replace(",", " "), a.getAlertType(), a.getStatus()));
        }
        for (GovExportBatch g : govBatchRepo.findByTenantIdOrderByExportedAtDesc(tenantId)) {
            sb.append(String.format("IF-08输出,%s,%s,记录数:%d,%s\n",
                    g.getBatchNo(), g.getReceiver(), g.getRecordCount(), g.getStatus()));
        }
        return sb.toString();
    }

    public List<GovExportBatch> listGovBatches() {
        return govBatchRepo.findByTenantIdOrderByExportedAtDesc(TenantContext.get().tenantId());
    }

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
