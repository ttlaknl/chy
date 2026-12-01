package com.longcare.controller;

import com.longcare.common.ApiResponse;
import com.longcare.common.TenantContext;
import com.longcare.config.DialectAdapterConfig;
import com.longcare.domain.*;
import com.longcare.repository.*;
import com.longcare.service.QcAndGovService;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.Instant;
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
    private final ComplaintRecordRepository complaintRepo;
    private final TrainingRecordRepository trainingRepo;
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
                                        ComplaintRecordRepository complaintRepo, TrainingRecordRepository trainingRepo,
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
        this.complaintRepo = complaintRepo;
        this.trainingRepo = trainingRepo;
        this.qcAndGovService = qcAndGovService;
        this.dialectConfig = dialectConfig;
    }

    @GetMapping("/health")
    public ApiResponse<Map<String, Object>> health() {
        return ApiResponse.ok(Map.of("status", "UP", "service", "longcare-backend", "dbVendor", dialectConfig.getActiveVendor()));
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
        result.put("trend7Days", List.of(58, 72, 64, 88, 76, 93, 82));
        return ApiResponse.ok(result);
    }

    @PostMapping("/dashboard/alerts/{id}/dispatch")
    public ApiResponse<QcAlert> dispatchAlert(@PathVariable String id, @RequestBody Map<String, String> body) {
        return ApiResponse.ok(qcAndGovService.dispatchAlert(id, body.get("taskType"), body.get("handlerName")));
    }

    @GetMapping("/xinchuang/matrix")
    public ApiResponse<Map<String, Object>> xinchuangMatrix() {
        return ApiResponse.ok(dialectConfig.getXinchuangMatrix());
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

    @GetMapping("/messages/templates")
    public ApiResponse<List<MessageTemplate>> listTemplates() {
        return ApiResponse.ok(msgTemplateRepo.findAll());
    }

    @GetMapping("/dicts")
    public ApiResponse<List<SysDict>> listDicts() {
        return ApiResponse.ok(dictRepo.findAll());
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

    @GetMapping("/training")
    public ApiResponse<List<TrainingRecord>> listTraining() {
        return ApiResponse.ok(trainingRepo.findByTenantId(TenantContext.get().tenantId()));
    }
}
