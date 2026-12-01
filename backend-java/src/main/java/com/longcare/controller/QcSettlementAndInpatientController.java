package com.longcare.controller;

import com.longcare.common.ApiResponse;
import com.longcare.domain.*;
import com.longcare.service.QcAndGovService;
import com.longcare.service.SelfPayAndInpatientService;
import com.longcare.service.SettlementAndFinanceService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class QcSettlementAndInpatientController {
    private final QcAndGovService qcGovService;
    private final SettlementAndFinanceService financeService;
    private final SelfPayAndInpatientService selfPayInpatientService;

    public QcSettlementAndInpatientController(QcAndGovService qcGovService,
                                              SettlementAndFinanceService financeService,
                                              SelfPayAndInpatientService selfPayInpatientService) {
        this.qcGovService = qcGovService;
        this.financeService = financeService;
        this.selfPayInpatientService = selfPayInpatientService;
    }

    // 质控与 G 端输出 (IF-08 单向)
    @GetMapping("/qc/rules")
    public ApiResponse<List<QcRule>> listQcRules() {
        return ApiResponse.ok(qcGovService.listRules());
    }

    @PostMapping("/qc/rules")
    public ApiResponse<QcRule> saveQcRule(@RequestBody QcRule rule) {
        return ApiResponse.ok(qcGovService.saveRule(rule));
    }

    @GetMapping("/qc/evaluations")
    public ApiResponse<List<QualityEvaluation>> listEvaluations() {
        return ApiResponse.ok(qcGovService.listEvaluations());
    }

    @PostMapping("/qc/evaluations")
    public ApiResponse<QualityEvaluation> createEvaluation(@RequestBody QualityEvaluation req) {
        return ApiResponse.ok(qcGovService.evaluateQuality(req));
    }

    @GetMapping("/qc/alerts")
    public ApiResponse<List<QcAlert>> listAlerts() {
        return ApiResponse.ok(qcGovService.listAlerts());
    }

    @PostMapping("/qc/sample")
    public ApiResponse<List<QcAlert>> sampleWorkOrders(@RequestBody(required = false) Map<String, Integer> body) {
        int count = body == null || body.get("count") == null ? 2 : body.get("count");
        return ApiResponse.ok(qcGovService.sampleWorkOrders(count));
    }

    @GetMapping("/qc/report/export")
    public ResponseEntity<byte[]> exportAuditReport() {
        String csv = qcGovService.exportAuditReportCsv();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"qc_audit_report.csv\"")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(csv.getBytes(StandardCharsets.UTF_8));
    }

    @GetMapping("/gov-export/batches")
    public ApiResponse<List<GovExportBatch>> listGovBatches() {
        return ApiResponse.ok(qcGovService.listGovBatches());
    }

    @PostMapping("/gov-export/batches")
    @SuppressWarnings("unchecked")
    public ApiResponse<GovExportBatch> exportGovBatch(@RequestBody Map<String, Object> body) {
        String receiver = (String) body.get("receiver");
        List<String> fields = (List<String>) body.get("authorizedFields");
        return ApiResponse.ok(qcGovService.exportGovUnidirectional(receiver, fields));
    }

    // 物理双账套、日终对账与过渡期清分
    @GetMapping("/settlements/medicare")
    public ApiResponse<List<MedicareSettlement>> listMedicare() {
        return ApiResponse.ok(financeService.listMedicareSettlements());
    }

    @PostMapping("/settlements/medicare")
    @SuppressWarnings("unchecked")
    public ApiResponse<MedicareSettlement> createMedicare(@RequestBody Map<String, Object> body) {
        String month = (String) body.getOrDefault("billingMonth", "2026-12");
        List<String> ids = (List<String>) body.get("workOrderIds");
        String ver = (String) body.get("policyVersion");
        return ApiResponse.ok(financeService.createMedicareSettlement(month, ids, ver));
    }

    @GetMapping("/settlements/commercial")
    public ApiResponse<List<CommercialSettlement>> listCommercial() {
        return ApiResponse.ok(financeService.listCommercialSettlements());
    }

    @PostMapping("/settlements/commercial")
    @SuppressWarnings("unchecked")
    public ApiResponse<CommercialSettlement> createCommercial(@RequestBody Map<String, Object> body) {
        String month = (String) body.getOrDefault("billingMonth", "2026-12");
        List<String> ids = (List<String>) body.get("orderIds");
        return ApiResponse.ok(financeService.createCommercialSettlement(month, ids));
    }

    @PostMapping("/reconciliation/run")
    public ApiResponse<List<ReconciliationDispute>> runReconciliation() {
        return ApiResponse.ok(financeService.runDailyReconciliation());
    }

    @GetMapping("/disputes")
    public ApiResponse<List<ReconciliationDispute>> listDisputes() {
        return ApiResponse.ok(financeService.listDisputes());
    }

    @PostMapping("/disputes")
    public ApiResponse<ReconciliationDispute> createDispute(@RequestBody ReconciliationDispute req) {
        return ApiResponse.ok(financeService.createDispute(req));
    }

    @PostMapping("/disputes/{id}/appeal")
    public ApiResponse<ReconciliationDispute> appealDispute(@PathVariable String id,
                                                            @RequestBody(required = false) Map<String, String> body) {
        return ApiResponse.ok(financeService.appealDispute(id, body == null ? null : body.get("reason")));
    }

    @PostMapping("/disputes/{id}/close")
    public ApiResponse<ReconciliationDispute> closeDispute(@PathVariable String id) {
        return ApiResponse.ok(financeService.closeDispute(id));
    }

    @GetMapping("/commissions/rules")
    public ApiResponse<List<CommissionRule>> listCommissionRules() {
        return ApiResponse.ok(financeService.listCommissionRules());
    }

    @PostMapping("/commissions/rules")
    public ApiResponse<CommissionRule> createCommissionRule(@RequestBody CommissionRule req) {
        return ApiResponse.ok(financeService.createCommissionRule(req));
    }

    @GetMapping("/commissions/bills")
    public ApiResponse<List<CommissionBill>> listCommissionBills() {
        return ApiResponse.ok(financeService.listCommissionBills());
    }

    @PostMapping("/commissions/bills/generate")
    public ApiResponse<List<CommissionBill>> generateCommissionBills(@RequestBody(required = false) Map<String, String> body) {
        return ApiResponse.ok(financeService.generateCommissionBills(body == null ? null : body.get("billingMonth")));
    }

    @PostMapping("/commissions/bills/{id}/to-clearing")
    public ApiResponse<ClearingInstruction> convertBillToClearing(@PathVariable String id) {
        return ApiResponse.ok(financeService.convertBillToClearing(id));
    }

    @GetMapping("/clearing/instructions")
    public ApiResponse<List<ClearingInstruction>> listClearing() {
        return ApiResponse.ok(financeService.listClearingInstructions());
    }

    @PostMapping("/clearing/instructions")
    public ApiResponse<ClearingInstruction> createClearing(@RequestBody ClearingInstruction req) {
        return ApiResponse.ok(financeService.createClearingInstruction(req));
    }

    @PostMapping("/clearing/instructions/{id}/offline-pay")
    public ApiResponse<ClearingInstruction> offlinePay(@PathVariable String id, @RequestBody Map<String, String> body) {
        return ApiResponse.ok(financeService.recordOfflinePayment(id, body.get("bankReceiptNo"), body.get("operatorId")));
    }

    @PostMapping("/clearing/instructions/{id}/finance-confirm")
    public ApiResponse<ClearingInstruction> financeConfirm(@PathVariable String id, @RequestBody Map<String, String> body) {
        return ApiResponse.ok(financeService.confirmFinanceDualReview(id, body.get("reviewerId")));
    }

    @PostMapping("/clearing/instructions/{id}/tax-proof")
    public ApiResponse<ClearingInstruction> taxProof(@PathVariable String id, @RequestBody Map<String, String> body) {
        return ApiResponse.ok(financeService.recordTaxProof(id, body.get("taxProofNo")));
    }

    // 自费分级目录
    @GetMapping("/self-pay/items")
    public ApiResponse<List<SelfPayItem>> listSelfPay(@RequestParam(required = false) String siteCode) {
        return ApiResponse.ok(selfPayInpatientService.listSelfPayItems(siteCode));
    }

    @PostMapping("/self-pay/items")
    public ApiResponse<SelfPayItem> createSelfPay(@RequestBody SelfPayItem req) {
        return ApiResponse.ok(selfPayInpatientService.createSelfPayItem(req));
    }

    @PatchMapping("/self-pay/items/{id}/price")
    public ApiResponse<SelfPayItem> updateSelfPayPrice(@PathVariable String id, @RequestBody Map<String, BigDecimal> body) {
        return ApiResponse.ok(selfPayInpatientService.updateSelfPayPrice(id, body.get("price")));
    }

    // 院前陪诊与院中陪护交接
    @GetMapping("/inpatient/orders")
    public ApiResponse<List<AccompanyOrder>> listInpatientOrders() {
        return ApiResponse.ok(selfPayInpatientService.listAccompanyOrders());
    }

    @PostMapping("/inpatient/orders")
    public ApiResponse<AccompanyOrder> createInpatientOrder(@RequestBody AccompanyOrder req) {
        return ApiResponse.ok(selfPayInpatientService.createAccompanyOrder(req));
    }

    @PostMapping("/inpatient/orders/{id}/check-in-shift")
    public ApiResponse<Map<String, Object>> checkInShift(@PathVariable String id, @RequestBody Map<String, String> body) {
        return ApiResponse.ok(selfPayInpatientService.checkInNextShift(id, body.get("staffId")));
    }

    @GetMapping("/inpatient/handovers")
    public ApiResponse<List<BedsideHandover>> listHandovers() {
        return ApiResponse.ok(selfPayInpatientService.listHandovers());
    }

    @PostMapping("/inpatient/handovers")
    public ApiResponse<BedsideHandover> createHandover(@RequestBody BedsideHandover req) {
        return ApiResponse.ok(selfPayInpatientService.createHandover(req));
    }

    @PostMapping("/inpatient/handovers/{id}/confirm")
    public ApiResponse<BedsideHandover> confirmHandover(@PathVariable String id) {
        return ApiResponse.ok(selfPayInpatientService.confirmHandover(id));
    }

    @PostMapping("/inpatient/check-discharge-conversion")
    public ApiResponse<List<LeadRecord>> triggerDischargeConversion() {
        return ApiResponse.ok(selfPayInpatientService.triggerDischargeConversion());
    }
}
