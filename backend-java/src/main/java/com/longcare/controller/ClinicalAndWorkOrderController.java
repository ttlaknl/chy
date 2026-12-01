package com.longcare.controller;

import com.longcare.common.ApiResponse;
import com.longcare.domain.*;
import com.longcare.service.CustomerClinicalService;
import com.longcare.service.WorkOrderLifecycleService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ClinicalAndWorkOrderController {
    private final CustomerClinicalService clinicalService;
    private final WorkOrderLifecycleService workOrderService;

    public ClinicalAndWorkOrderController(CustomerClinicalService clinicalService,
                                          WorkOrderLifecycleService workOrderService) {
        this.clinicalService = clinicalService;
        this.workOrderService = workOrderService;
    }

    @GetMapping("/customers")
    public ApiResponse<List<CareReceiver>> listCustomers() {
        return ApiResponse.ok(clinicalService.listCustomers());
    }

    @GetMapping("/customers/{id}")
    public ApiResponse<CareReceiver> getCustomer(@PathVariable String id) {
        return ApiResponse.ok(clinicalService.getCustomer(id));
    }

    @PostMapping("/customers")
    public ApiResponse<CareReceiver> createCustomer(@RequestBody CareReceiver req) {
        return ApiResponse.ok(clinicalService.createCustomer(req));
    }

    @PostMapping("/customers/{id}/hospitalization")
    public ApiResponse<Map<String, Object>> hospitalize(@PathVariable String id,
                                                        @RequestBody(required = false) Map<String, String> body) {
        String reason = body == null ? "医保推送在院留观" : body.get("reason");
        return ApiResponse.ok(clinicalService.triggerHospitalization(id, reason));
    }

    @PostMapping("/customers/{id}/discharge")
    public ApiResponse<Map<String, Object>> discharge(@PathVariable String id) {
        return ApiResponse.ok(clinicalService.triggerDischarge(id));
    }

    @GetMapping("/assessments")
    public ApiResponse<List<Assessment>> listAssessments() {
        return ApiResponse.ok(clinicalService.listAssessments());
    }

    @PostMapping("/assessments")
    public ApiResponse<Assessment> createAssessment(@RequestBody Assessment req) {
        return ApiResponse.ok(clinicalService.createAssessment(req));
    }

    @PostMapping("/assessments/{id}/deliver")
    public ApiResponse<Assessment> deliverAssessment(@PathVariable String id) {
        return ApiResponse.ok(clinicalService.deliverAssessment(id));
    }

    @GetMapping("/plans")
    public ApiResponse<List<CarePlan>> listPlans() {
        return ApiResponse.ok(clinicalService.listPlans());
    }

    @PostMapping("/plans")
    public ApiResponse<CarePlan> createPlan(@RequestBody CarePlan req) {
        return ApiResponse.ok(clinicalService.createPlan(req));
    }

    @PostMapping("/plans/{id}/sign-three-party")
    public ApiResponse<CarePlan> signPlan(@PathVariable String id) {
        return ApiResponse.ok(clinicalService.signPlanThreeParty(id));
    }

    @GetMapping("/contracts")
    public ApiResponse<List<ContractRecord>> listContracts() {
        return ApiResponse.ok(clinicalService.listContracts());
    }

    @PostMapping("/contracts")
    public ApiResponse<ContractRecord> createContract(@RequestBody ContractRecord req) {
        return ApiResponse.ok(clinicalService.createContract(req));
    }

    @GetMapping("/work-orders")
    public ApiResponse<List<WorkOrder>> listWorkOrders() {
        return ApiResponse.ok(workOrderService.listWorkOrders());
    }

    @GetMapping("/work-orders/{id}")
    public ApiResponse<Map<String, Object>> getWorkOrder(@PathVariable String id) {
        return ApiResponse.ok(workOrderService.getWorkOrderDetail(id));
    }

    @PostMapping("/work-orders/recommend")
    @SuppressWarnings("unchecked")
    public ApiResponse<List<Map<String, Object>>> recommend(@RequestBody Map<String, Object> body) {
        String customerId = (String) body.get("customerId");
        List<String> itemCodes = (List<String>) body.get("itemCodes");
        return ApiResponse.ok(workOrderService.recommendCandidates(customerId, itemCodes));
    }

    @PostMapping("/work-orders/from-plan/{planId}")
    public ApiResponse<Map<String, Object>> createFromPlan(@PathVariable String planId,
                                                           @RequestBody(required = false) Map<String, String> body) {
        String staffId = body == null ? null : body.get("staffId");
        return ApiResponse.ok(workOrderService.createFromPlan(planId, staffId, Instant.now()));
    }

    @PostMapping("/work-orders/{id}/accept")
    public ApiResponse<WorkOrder> accept(@PathVariable String id) {
        return ApiResponse.ok(workOrderService.acceptOrder(id));
    }

    @PostMapping("/work-orders/{id}/check-in")
    public ApiResponse<WorkOrder> checkIn(@PathVariable String id, @RequestBody Map<String, Object> body) {
        Double lat = body.get("lat") == null ? 30.553 : ((Number) body.get("lat")).doubleValue();
        Double lng = body.get("lng") == null ? 114.219 : ((Number) body.get("lng")).doubleValue();
        String watermarkHash = (String) body.get("watermarkPhotoHash");
        Long mono = body.get("monotonicClockMs") == null ? 1000L : ((Number) body.get("monotonicClockMs")).longValue();
        return ApiResponse.ok(workOrderService.checkIn(id, lat, lng, watermarkHash, mono));
    }

    @PostMapping("/work-orders/{id}/check-out")
    public ApiResponse<WorkOrder> checkOut(@PathVariable String id, @RequestBody Map<String, Object> body) {
        String sop = (String) body.get("sopCompletedJson");
        String vitals = (String) body.get("vitalsJson");
        String watermark = (String) body.get("watermarkPhotoHash");
        Integer dur = body.get("durationMinutes") == null ? 35 : ((Number) body.get("durationMinutes")).intValue();
        return ApiResponse.ok(workOrderService.checkOut(id, sop, vitals, watermark, dur));
    }

    @PostMapping("/work-orders/{id}/confirm")
    public ApiResponse<WorkOrder> confirm(@PathVariable String id, @RequestBody Map<String, Object> body) {
        String track = (String) body.get("signTrack");
        String signerId = (String) body.get("signerId");
        String signerRole = (String) body.get("signerRole");
        String paperQr = (String) body.get("paperQrCode");
        Long capturedAt = body.get("capturedAtEpochMs") == null ? System.currentTimeMillis() : ((Number) body.get("capturedAtEpochMs")).longValue();
        return ApiResponse.ok(workOrderService.confirmDualTrack(id, track, signerId, signerRole, paperQr, capturedAt));
    }

    @PostMapping("/work-orders/{id}/offline-sync")
    @SuppressWarnings("unchecked")
    public ResponseEntity<ApiResponse<Map<String, Object>>> offlineSync(@PathVariable String id, @RequestBody Map<String, Object> body) {
        List<Map<String, Object>> packets = (List<Map<String, Object>>) body.get("packets");
        Map<String, Object> res = workOrderService.offlineSync(id, packets);
        boolean accepted = Boolean.TRUE.equals(res.get("accepted"));
        if (!accepted) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(new ApiResponse<>("OFFLINE_TAMPER_DETECTED", String.valueOf(res.get("reason")), res));
        }
        return ResponseEntity.ok(ApiResponse.ok(res));
    }

    @PostMapping("/work-orders/{id}/exception")
    public ApiResponse<WorkOrder> reportException(@PathVariable String id, @RequestBody Map<String, String> body) {
        return ApiResponse.ok(workOrderService.reportException(id, body.get("reason")));
    }

    @PostMapping("/work-orders/{id}/auto-qc")
    public ApiResponse<WorkOrder> autoQc(@PathVariable String id) {
        return ApiResponse.ok(workOrderService.runAutoQc(id));
    }
}
