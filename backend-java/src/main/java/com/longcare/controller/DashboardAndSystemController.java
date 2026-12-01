package com.longcare.controller;

import com.longcare.common.ApiResponse;
import com.longcare.common.BusinessException;
import com.longcare.common.TenantContext;
import com.longcare.config.DialectAdapterConfig;
import com.longcare.domain.*;
import com.longcare.repository.*;
import com.longcare.service.QcAndGovService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.*;

@RestController
@RequestMapping("/api")
public class DashboardAndSystemController {
    private final CareReceiverRepository customerRepo;
    private final WorkOrderRepository workOrderRepo;
    private final MedicareSettlementRepository medicareRepo;
    private final CommercialSettlementRepository commercialRepo;
    private final QcAlertRepository alertRepo;
    private final PromotionMaterialRepository promoRepo;
    private final LeadRecordRepository leadRepo;
    private final TenantOrgRepository tenantRepo;
    private final RolePermissionRepository roleRepo;
    private final EtlJobRepository etlRepo;
    private final ApiGatewayEndpointRepository gatewayRepo;
    private final AuditLogRepository auditRepo;
    private final ApiMessageLogRepository apiMsgRepo;
    private final PlatformConfigRepository configRepo;
    private final MessageTemplateRepository msgTemplateRepo;
    private final SysDictRepository dictRepo;
    private final SysUserAccountRepository accountRepo;
    private final FamilyReviewRepository reviewRepo;
    private final RegionalAdapterConfigRepository adapterRepo;
    private final AssessmentRepository assessmentRepo;
    private final StaffCertificationRepository certRepo;
    private final ReconciliationDisputeRepository disputeRepo;
    private final ComplaintRecordRepository complaintRepo;
    private final TrainingRecordRepository trainingRepo;
    private final FollowUpTaskRepository followUpRepo;
    private final ExceptionRecordRepository exceptionRepo;
    private final QcAndGovService qcAndGovService;
    private final DialectAdapterConfig dialectConfig;

    public DashboardAndSystemController(CareReceiverRepository customerRepo, WorkOrderRepository workOrderRepo,
                                        MedicareSettlementRepository medicareRepo, CommercialSettlementRepository commercialRepo,
                                        QcAlertRepository alertRepo, PromotionMaterialRepository promoRepo,
                                        LeadRecordRepository leadRepo, TenantOrgRepository tenantRepo,
                                        RolePermissionRepository roleRepo, EtlJobRepository etlRepo,
                                        ApiGatewayEndpointRepository gatewayRepo, AuditLogRepository auditRepo,
                                        ApiMessageLogRepository apiMsgRepo, PlatformConfigRepository configRepo,
                                        MessageTemplateRepository msgTemplateRepo, SysDictRepository dictRepo,
                                        SysUserAccountRepository accountRepo, FamilyReviewRepository reviewRepo,
                                        RegionalAdapterConfigRepository adapterRepo, AssessmentRepository assessmentRepo,
                                        StaffCertificationRepository certRepo, ReconciliationDisputeRepository disputeRepo,
                                        ComplaintRecordRepository complaintRepo, TrainingRecordRepository trainingRepo,
                                        FollowUpTaskRepository followUpRepo, ExceptionRecordRepository exceptionRepo,
                                        QcAndGovService qcAndGovService, DialectAdapterConfig dialectConfig) {
        this.customerRepo = customerRepo;
        this.workOrderRepo = workOrderRepo;
        this.medicareRepo = medicareRepo;
        this.commercialRepo = commercialRepo;
        this.alertRepo = alertRepo;
        this.promoRepo = promoRepo;
        this.leadRepo = leadRepo;
        this.tenantRepo = tenantRepo;
        this.roleRepo = roleRepo;
        this.etlRepo = etlRepo;
        this.gatewayRepo = gatewayRepo;
        this.auditRepo = auditRepo;
        this.apiMsgRepo = apiMsgRepo;
        this.configRepo = configRepo;
        this.msgTemplateRepo = msgTemplateRepo;
        this.dictRepo = dictRepo;
        this.accountRepo = accountRepo;
        this.reviewRepo = reviewRepo;
        this.adapterRepo = adapterRepo;
        this.assessmentRepo = assessmentRepo;
        this.certRepo = certRepo;
        this.disputeRepo = disputeRepo;
        this.complaintRepo = complaintRepo;
        this.trainingRepo = trainingRepo;
        this.followUpRepo = followUpRepo;
        this.exceptionRepo = exceptionRepo;
        this.qcAndGovService = qcAndGovService;
        this.dialectConfig = dialectConfig;
    }

    @GetMapping("/health")
    public ApiResponse<Map<String, Object>> health() {
        return ApiResponse.ok(Map.of("status", "UP", "service", "longcare-backend", "dbVendor", dialectConfig.getActiveVendor()));
    }

    @GetMapping("/auth/accounts")
    public ApiResponse<List<SysUserAccount>> listAccounts() {
        return ApiResponse.ok(accountRepo.findByTenantIdOrderBySortOrderAsc(TenantContext.get().tenantId()));
    }

    @GetMapping("/notifications/summary")
    public ApiResponse<Map<String, Object>> notificationsSummary() {
        String tid = TenantContext.get().tenantId();
        long openAlerts = alertRepo.findByTenantIdOrderByCreatedAtDesc(tid).stream()
                .filter(a -> "OPEN".equalsIgnoreCase(a.getStatus())).count();
        LocalDate warnDate = LocalDate.now().plusDays(30);
        long certAlerts = certRepo.findByTenantId(tid).stream()
                .filter(c -> c.getExpireDate().isBefore(warnDate)).count();
        long openDisputes = disputeRepo.findByTenantId(tid).stream()
                .filter(d -> !"CLOSED".equalsIgnoreCase(d.getStatus())).count();
        long openComplaints = complaintRepo.findByTenantIdOrderByCreatedAtDesc(tid).stream()
                .filter(c -> !"CLOSED".equalsIgnoreCase(c.getStatus())).count();
        long openFollowUps = followUpRepo.findByTenantIdOrderByDueDateAsc(tid).stream()
                .filter(f -> !"DONE".equalsIgnoreCase(f.getStatus())).count();
        long openExceptions = exceptionRepo.findByTenantIdOrderByCreatedAtDesc(tid).stream()
                .filter(e -> !"RESOLVED".equalsIgnoreCase(e.getStatus())).count();

        return ApiResponse.ok(Map.of(
                "total", openAlerts + certAlerts + openDisputes + openComplaints + openFollowUps + openExceptions,
                "openAlerts", openAlerts,
                "certAlerts", certAlerts,
                "openDisputes", openDisputes,
                "openComplaints", openComplaints,
                "openFollowUps", openFollowUps,
                "openExceptions", openExceptions
        ));
    }

    @GetMapping("/dashboard/overview")
    public ApiResponse<Map<String, Object>> overview() {
        String tenantId = TenantContext.get().tenantId();
        List<CareReceiver> customers = customerRepo.findByTenantId(tenantId);
        List<WorkOrder> orders = workOrderRepo.findByTenantId(tenantId);
        long abnormal = orders.stream().filter(w -> List.of("QC_RECTIFYING", "EXCEPTION_REVIEW").contains(w.getStatus())).count();
        BigDecimal medicareTotal = medicareRepo.findByTenantId(tenantId).stream()
                .map(MedicareSettlement::getTotalAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal commercialTotal = commercialRepo.findByTenantId(tenantId).stream()
                .map(CommercialSettlement::getTotalAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        long totalPv = promoRepo.findByTenantId(tenantId).stream().mapToLong(m -> m.getPvCount() == null ? 0 : m.getPvCount()).sum();
        long totalUv = promoRepo.findByTenantId(tenantId).stream().mapToLong(m -> m.getUvCount() == null ? 0 : m.getUvCount()).sum();

        LocalDate today = LocalDate.now();
        ZoneId zone = ZoneId.systemDefault();
        List<Map<String, Object>> trend7Days = new ArrayList<>();
        for (int offset = 6; offset >= 0; offset--) {
            LocalDate day = today.minusDays(offset);
            long dayTotal = orders.stream()
                    .filter(w -> w.getCreatedAt() != null && LocalDate.ofInstant(w.getCreatedAt(), zone).equals(day))
                    .count();
            long dayCompleted = orders.stream()
                    .filter(w -> w.getCreatedAt() != null && LocalDate.ofInstant(w.getCreatedAt(), zone).equals(day))
                    .filter(w -> List.of("PENDING_SETTLEMENT", "SETTLEMENT_LOCKED", "SETTLED").contains(w.getStatus()))
                    .count();
            Map<String, Object> pt = new LinkedHashMap<>();
            pt.put("date", day.toString().substring(5));
            pt.put("total", dayTotal);
            pt.put("completed", dayCompleted);
            trend7Days.add(pt);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("activeCustomers", customers.size());
        result.put("totalWorkOrders", orders.size());
        result.put("abnormalWorkOrders", abnormal);
        result.put("medicareAmount", medicareTotal);
        result.put("commercialAmount", commercialTotal);
        result.put("promoPv", totalPv);
        result.put("promoUv", totalUv);
        result.put("leadCount", leadRepo.findByTenantId(tenantId).size());
        result.put("alerts", alertRepo.findByTenantIdOrderByCreatedAtDesc(tenantId));
        result.put("trend7Days", trend7Days);
        return ApiResponse.ok(result);
    }

    @PostMapping("/dashboard/alerts/{id}/dispatch")
    public ApiResponse<QcAlert> dispatchAlert(@PathVariable String id, @RequestBody Map<String, String> body) {
        return ApiResponse.ok(qcAndGovService.dispatchAlert(
                id, body.get("taskType"), body.get("handlerName"), body.get("targetMaterialId")));
    }

    @GetMapping("/xinchuang/matrix")
    public ApiResponse<Map<String, Object>> xinchuangMatrix() {
        return ApiResponse.ok(dialectConfig.getXinchuangMatrix());
    }

    @GetMapping("/gateway/adapters")
    public ApiResponse<List<RegionalAdapterConfig>> listAdapters() {
        return ApiResponse.ok(adapterRepo.findAll());
    }

    @PostMapping("/gateway/adapter/{city}/qualify")
    public ApiResponse<Map<String, Object>> checkRegionalEligibility(@PathVariable String city, @RequestBody Map<String, String> body) {
        RegionalAdapterConfig adapter = adapterRepo.findByAdapterKey(city)
                .orElseThrow(() -> new BusinessException("ADAPTER_NOT_FOUND", "未配置的地方医保适配器：" + city, HttpStatus.NOT_FOUND));
        String archiveNo = body.get("archiveNo");
        String customerId = body.get("customerId");
        CareReceiver customer = customerRepo.findByTenantId(TenantContext.get().tenantId()).stream()
                .filter(c -> (customerId != null && customerId.equals(c.getId()))
                        || (archiveNo != null && archiveNo.equals(c.getArchiveNo())))
                .findFirst()
                .orElseThrow(() -> new BusinessException("CUSTOMER_NOT_FOUND", "未在库中找到对应参保人档案", HttpStatus.NOT_FOUND));
        boolean hasDeliveredAssessment = assessmentRepo.findByCustomerId(customer.getId()).stream()
                .anyMatch(a -> "DELIVERED".equalsIgnoreCase(a.getStatus()) || "APPROVED".equalsIgnoreCase(a.getStatus()));
        return ApiResponse.ok(Map.of(
                "cityCode", adapter.getCityCode(),
                "cityName", adapter.getCityName(),
                "protocol", adapter.getProtocol(),
                "customerId", customer.getId(),
                "customerName", customer.getName(),
                "fundingType", customer.getFundingType(),
                "disabilityLevel", customer.getDisabilityLevel(),
                "eligible", "MEDICARE".equalsIgnoreCase(customer.getFundingType()) && !"TERMINATED".equalsIgnoreCase(customer.getStatus()),
                "assessmentDelivered", hasDeliveredAssessment,
                "checkedAt", Instant.now().toString()
        ));
    }

    @PostMapping("/gateway/adapter/{city}/hospital-status")
    public ApiResponse<Map<String, Object>> checkRegionalHospitalStatus(@PathVariable String city, @RequestBody Map<String, String> body) {
        RegionalAdapterConfig adapter = adapterRepo.findByAdapterKey(city)
                .orElseThrow(() -> new BusinessException("ADAPTER_NOT_FOUND", "未配置的地方医保适配器：" + city, HttpStatus.NOT_FOUND));
        String customerId = body.get("customerId");
        CareReceiver customer = customerRepo.findById(customerId == null ? "" : customerId)
                .orElseThrow(() -> new BusinessException("CUSTOMER_NOT_FOUND", "未找到参保人档案", HttpStatus.NOT_FOUND));
        boolean inHospital = "HOSPITALIZED_PAUSED".equalsIgnoreCase(customer.getStatus());
        return ApiResponse.ok(Map.of(
                "cityCode", adapter.getCityCode(),
                "cityName", adapter.getCityName(),
                "customerId", customer.getId(),
                "inHospital", inHospital,
                "meltFuseAlert", inHospital,
                "checkedAt", Instant.now().toString()
        ));
    }

    @GetMapping("/reviews")
    public ApiResponse<List<FamilyReview>> listReviews() {
        return ApiResponse.ok(reviewRepo.findByTenantIdOrderByCreatedAtDesc(TenantContext.get().tenantId()));
    }

    @PostMapping("/reviews")
    public ApiResponse<FamilyReview> createReview(@RequestBody FamilyReview req) {
        if (req.getId() == null) req.setId("REV-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        req.setTenantId(TenantContext.get().tenantId());
        return ApiResponse.ok(reviewRepo.save(req));
    }

    @GetMapping("/exceptions")
    public ApiResponse<List<ExceptionRecord>> listExceptions() {
        return ApiResponse.ok(exceptionRepo.findByTenantIdOrderByCreatedAtDesc(TenantContext.get().tenantId()));
    }

    @PostMapping("/exceptions")
    public ApiResponse<ExceptionRecord> createException(@RequestBody ExceptionRecord req) {
        if (req.getId() == null) req.setId("EX-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        req.setTenantId(TenantContext.get().tenantId());
        if (req.getCode() == null) req.setCode("EX-" + System.currentTimeMillis() % 100000);
        return ApiResponse.ok(exceptionRepo.save(req));
    }

    @PostMapping("/exceptions/{id}/resolve")
    public ApiResponse<ExceptionRecord> resolveException(@PathVariable String id,
                                                         @RequestBody(required = false) Map<String, String> body) {
        ExceptionRecord ex = exceptionRepo.findById(id)
                .orElseThrow(() -> new BusinessException("NOT_FOUND", "异常记录不存在"));
        if (body != null && body.get("measure") != null) ex.setMeasure(body.get("measure"));
        ex.setStatus("RESOLVED");
        return ApiResponse.ok(exceptionRepo.save(ex));
    }

    @GetMapping("/follow-ups")
    public ApiResponse<List<FollowUpTask>> listFollowUps() {
        return ApiResponse.ok(followUpRepo.findByTenantIdOrderByDueDateAsc(TenantContext.get().tenantId()));
    }

    @PostMapping("/follow-ups")
    public ApiResponse<FollowUpTask> createFollowUp(@RequestBody FollowUpTask req) {
        if (req.getId() == null) req.setId("FU-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        req.setTenantId(TenantContext.get().tenantId());
        if (req.getDueDate() == null) req.setDueDate(LocalDate.now().plusDays(7));
        return ApiResponse.ok(followUpRepo.save(req));
    }

    @PostMapping("/follow-ups/scan")
    public ApiResponse<List<FollowUpTask>> scanFollowUps() {
        String tid = TenantContext.get().tenantId();
        List<FollowUpTask> existing = followUpRepo.findByTenantIdOrderByDueDateAsc(tid);
        List<FollowUpTask> created = new ArrayList<>();
        for (CareReceiver c : customerRepo.findByTenantId(tid)) {
            boolean hasOpen = existing.stream().anyMatch(f -> c.getId().equals(f.getCustomerId()) && !"DONE".equals(f.getStatus()));
            if (!hasOpen) {
                FollowUpTask task = new FollowUpTask();
                task.setId("FU-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
                task.setTenantId(tid);
                task.setTaskType("MEDICARE".equalsIgnoreCase(c.getFundingType()) ? "REASSESSMENT_DUE" : "SELF_PAY_RENEWAL");
                task.setCustomerId(c.getId());
                task.setCustomerName(c.getName());
                task.setDueDate(LocalDate.now().plusDays(14));
                task.setOwnerName("客户运营专员");
                task.setNote("系统定期扫描生成：" + c.getName() + " 复评/续约提醒");
                task.setStatus("OPEN");
                created.add(followUpRepo.save(task));
            }
        }
        return ApiResponse.ok(created);
    }

    @PostMapping("/follow-ups/{id}/complete")
    public ApiResponse<FollowUpTask> completeFollowUp(@PathVariable String id) {
        FollowUpTask t = followUpRepo.findById(id)
                .orElseThrow(() -> new BusinessException("NOT_FOUND", "跟进任务不存在"));
        t.setStatus("DONE");
        return ApiResponse.ok(followUpRepo.save(t));
    }

    @GetMapping("/tenants")
    public ApiResponse<List<TenantOrg>> listTenants() {
        return ApiResponse.ok(tenantRepo.findByTenantId(TenantContext.get().tenantId()));
    }

    @PostMapping("/tenants")
    public ApiResponse<TenantOrg> createTenant(@RequestBody TenantOrg req) {
        if (req.getId() == null) req.setId("O-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        req.setTenantId(TenantContext.get().tenantId());
        return ApiResponse.ok(tenantRepo.save(req));
    }

    @PutMapping("/tenants/{id}")
    public ApiResponse<TenantOrg> updateTenant(@PathVariable String id, @RequestBody TenantOrg req) {
        req.setId(id);
        req.setTenantId(TenantContext.get().tenantId());
        return ApiResponse.ok(tenantRepo.save(req));
    }

    @GetMapping("/roles")
    public ApiResponse<List<RolePermission>> listRoles() {
        return ApiResponse.ok(roleRepo.findByTenantId(TenantContext.get().tenantId()));
    }

    @PostMapping("/roles")
    public ApiResponse<RolePermission> createRole(@RequestBody RolePermission req) {
        if (req.getId() == null) req.setId("R-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        req.setTenantId(TenantContext.get().tenantId());
        return ApiResponse.ok(roleRepo.save(req));
    }

    @PutMapping("/roles/{id}")
    public ApiResponse<RolePermission> updateRole(@PathVariable String id, @RequestBody RolePermission req) {
        req.setId(id);
        req.setTenantId(TenantContext.get().tenantId());
        return ApiResponse.ok(roleRepo.save(req));
    }

    @GetMapping("/etl/jobs")
    public ApiResponse<List<EtlJob>> listEtlJobs() {
        return ApiResponse.ok(etlRepo.findByTenantId(TenantContext.get().tenantId()));
    }

    @PostMapping("/etl/jobs/{id}/run")
    public ApiResponse<EtlJob> runEtlJob(@PathVariable String id) {
        EtlJob job = etlRepo.findById(id).orElseThrow();
        job.setLastRunAt(Instant.now());
        job.setStatus("SUCCESS");
        return ApiResponse.ok(etlRepo.save(job));
    }

    @GetMapping("/gateway/endpoints")
    public ApiResponse<List<ApiGatewayEndpoint>> listGatewayEndpoints() {
        return ApiResponse.ok(gatewayRepo.findAll());
    }

    @GetMapping("/audit/logs")
    public ApiResponse<List<AuditLog>> listAuditLogs() {
        return ApiResponse.ok(auditRepo.findByTenantIdOrderByCreatedAtDesc(TenantContext.get().tenantId()));
    }

    @GetMapping("/audit/messages")
    public ApiResponse<List<ApiMessageLog>> listApiMessages() {
        return ApiResponse.ok(apiMsgRepo.findByTenantIdOrderByCreatedAtDesc(TenantContext.get().tenantId()));
    }

    @GetMapping("/config/params")
    public ApiResponse<List<PlatformConfig>> listConfigs() {
        return ApiResponse.ok(configRepo.findAll());
    }

    @PostMapping("/config/params")
    public ApiResponse<PlatformConfig> saveConfig(@RequestBody PlatformConfig req) {
        if (req.getId() == null) req.setId("CF-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        return ApiResponse.ok(configRepo.save(req));
    }

    @PutMapping("/config/params/{id}")
    public ApiResponse<PlatformConfig> updateConfig(@PathVariable String id, @RequestBody PlatformConfig req) {
        req.setId(id);
        return ApiResponse.ok(configRepo.save(req));
    }

    @GetMapping("/messages/templates")
    public ApiResponse<List<MessageTemplate>> listTemplates() {
        return ApiResponse.ok(msgTemplateRepo.findAll());
    }

    @PostMapping("/messages/templates")
    public ApiResponse<MessageTemplate> saveTemplate(@RequestBody MessageTemplate req) {
        if (req.getId() == null) req.setId("MS-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        return ApiResponse.ok(msgTemplateRepo.save(req));
    }

    @GetMapping("/dicts")
    public ApiResponse<List<SysDict>> listDicts() {
        return ApiResponse.ok(dictRepo.findAll());
    }

    @PostMapping("/dicts")
    public ApiResponse<SysDict> saveDict(@RequestBody SysDict req) {
        if (req.getId() == null) req.setId("DI-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        return ApiResponse.ok(dictRepo.save(req));
    }

    @GetMapping("/complaints")
    public ApiResponse<List<ComplaintRecord>> listComplaints() {
        List<ComplaintRecord> list = complaintRepo.findByTenantIdOrderByCreatedAtDesc(TenantContext.get().tenantId());
        Instant now = Instant.now();
        for (ComplaintRecord c : list) {
            if ("OPEN".equals(c.getStatus()) && c.getSlaDeadlineAt() != null && now.isAfter(c.getSlaDeadlineAt())) {
                c.setEscalated(true);
                c.setStatus("ESCALATED");
            }
        }
        return ApiResponse.ok(list);
    }

    @PostMapping("/complaints")
    public ApiResponse<ComplaintRecord> createComplaint(@RequestBody ComplaintRecord req) {
        if (req.getId() == null) req.setId("CP-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        req.setTenantId(TenantContext.get().tenantId());
        if (req.getCode() == null) req.setCode("CMP-" + System.currentTimeMillis() % 100000);
        req.setSlaDeadlineAt(Instant.now().plus(48, ChronoUnit.HOURS));
        return ApiResponse.ok(complaintRepo.save(req));
    }

    @PostMapping("/complaints/{id}/respond")
    public ApiResponse<ComplaintRecord> respondComplaint(@PathVariable String id) {
        ComplaintRecord c = complaintRepo.findById(id)
                .orElseThrow(() -> new BusinessException("NOT_FOUND", "投诉工单不存在"));
        c.setStatus("RESPONDED");
        return ApiResponse.ok(complaintRepo.save(c));
    }

    @PostMapping("/complaints/{id}/close")
    public ApiResponse<ComplaintRecord> closeComplaint(@PathVariable String id) {
        ComplaintRecord c = complaintRepo.findById(id)
                .orElseThrow(() -> new BusinessException("NOT_FOUND", "投诉工单不存在"));
        c.setStatus("CLOSED");
        return ApiResponse.ok(complaintRepo.save(c));
    }

    @GetMapping("/training")
    public ApiResponse<List<TrainingRecord>> listTraining() {
        return ApiResponse.ok(trainingRepo.findByTenantId(TenantContext.get().tenantId()));
    }

    @PostMapping("/training")
    public ApiResponse<TrainingRecord> createTraining(@RequestBody TrainingRecord req) {
        if (req.getId() == null) req.setId("TR-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        req.setTenantId(TenantContext.get().tenantId());
        return ApiResponse.ok(trainingRepo.save(req));
    }
}
