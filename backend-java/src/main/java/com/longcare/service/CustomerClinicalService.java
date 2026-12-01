package com.longcare.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.longcare.common.BusinessException;
import com.longcare.common.GmCryptoService;
import com.longcare.common.TenantAccessGuard;
import com.longcare.common.TenantContext;
import com.longcare.domain.*;
import com.longcare.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;

@Service
public class CustomerClinicalService {
    private final CareReceiverRepository customerRepo;
    private final AssessmentRepository assessmentRepo;
    private final CarePlanRepository planRepo;
    private final ContractRecordRepository contractRepo;
    private final CatalogItemRepository catalogRepo;
    private final WorkOrderRepository workOrderRepo;
    private final QcAlertRepository qcAlertRepo;
    private final TenantAccessGuard tenantAccessGuard;
    private final GmCryptoService gmCryptoService;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;

    public CustomerClinicalService(CareReceiverRepository customerRepo,
                                   AssessmentRepository assessmentRepo,
                                   CarePlanRepository planRepo,
                                   ContractRecordRepository contractRepo,
                                   CatalogItemRepository catalogRepo,
                                   WorkOrderRepository workOrderRepo,
                                   QcAlertRepository qcAlertRepo,
                                   TenantAccessGuard tenantAccessGuard,
                                   GmCryptoService gmCryptoService,
                                   AuditService auditService,
                                   ObjectMapper objectMapper) {
        this.customerRepo = customerRepo;
        this.assessmentRepo = assessmentRepo;
        this.planRepo = planRepo;
        this.contractRepo = contractRepo;
        this.catalogRepo = catalogRepo;
        this.workOrderRepo = workOrderRepo;
        this.qcAlertRepo = qcAlertRepo;
        this.tenantAccessGuard = tenantAccessGuard;
        this.gmCryptoService = gmCryptoService;
        this.auditService = auditService;
        this.objectMapper = objectMapper;
    }

    public List<CareReceiver> listCustomers() {
        TenantContext.TenantInfo ctx = TenantContext.get();
        return customerRepo.findByTenantId(ctx.tenantId()).stream()
                .filter(c -> {
                    if ("FRANCHISEE".equalsIgnoreCase(ctx.role())) return ctx.orgId().equals(c.getOrgId());
                    if ("SITE_MANAGER".equalsIgnoreCase(ctx.role()) && !"ALL".equalsIgnoreCase(ctx.siteId())) {
                        return ctx.siteId().equals(c.getSiteId());
                    }
                    return true;
                }).toList();
    }

    public CareReceiver getCustomer(String id) {
        CareReceiver c = customerRepo.findById(id)
                .orElseThrow(() -> new BusinessException("NOT_FOUND", "客户档案不存在"));
        tenantAccessGuard.assertAccess(c.getTenantId(), c.getOrgId(), c.getSiteId());
        return c;
    }

    public CareReceiver createCustomer(CareReceiver req) {
        if (req.getId() == null) req.setId("CU-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        req.setTenantId(TenantContext.get().tenantId());
        if (req.getOrgId() == null) req.setOrgId(TenantContext.get().orgId());
        if (req.getSiteId() == null) req.setSiteId("SITE-01");
        if (req.getArchiveNo() == null) req.setArchiveNo("WH-C-" + System.currentTimeMillis() % 10000);
        if (isBlank(req.getIdNoEncrypted())) {
            throw new BusinessException("ID_NO_REQUIRED", "身份证号为必填项（将通过 SM4 加密落库）");
        }
        String rawId = req.getIdNoEncrypted().trim();
        req.setIdNoMasked(gmCryptoService.maskIdCard(rawId));
        req.setIdNoEncrypted(gmCryptoService.sm4Encrypt(rawId));
        if (!isBlank(req.getPhoneEncrypted())) {
            String rawPhone = req.getPhoneEncrypted().trim();
            req.setPhoneMasked(gmCryptoService.maskPhone(rawPhone));
            req.setPhoneEncrypted(gmCryptoService.sm4Encrypt(rawPhone));
        }
        return customerRepo.save(req);
    }

    @Transactional
    public Map<String, Object> triggerHospitalization(String customerId, String reason) {
        CareReceiver customer = getCustomer(customerId);
        customer.setStatus("HOSPITALIZED_PAUSED");
        customerRepo.save(customer);

        int pausedOrders = 0;
        for (WorkOrder wo : workOrderRepo.findByCustomerId(customerId)) {
            if ("MEDICARE".equalsIgnoreCase(wo.getFundingType())
                    && List.of("PENDING_DISPATCH", "DISPATCHED", "ACCEPTED").contains(wo.getStatus())) {
                wo.setStatus("PAUSED_HOSPITAL");
                wo.setExceptionReason("住院熔断暂停：" + (reason == null ? "在院留观" : reason));
                workOrderRepo.save(wo);
                pausedOrders++;
            }
        }

        QcAlert alert = new QcAlert();
        alert.setId("AL-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        alert.setTenantId(customer.getTenantId());
        alert.setAlertType("住院状态熔断");
        alert.setTargetRef(customer.getName() + " (" + customer.getArchiveNo() + ")");
        alert.setSource("IF-10 住院状态接口");
        alert.setStatus("OPEN");
        qcAlertRepo.save(alert);

        auditService.log(customer.getTenantId(), TenantContext.get().userId(),
                "HOSPITAL_FUSE", "PAUSE", "Customer " + customerId + " paused, orders=" + pausedOrders, "SUCCESS");
        return Map.of("customerId", customerId, "status", "HOSPITALIZED_PAUSED", "pausedWorkOrders", pausedOrders);
    }

    @Transactional
    public Map<String, Object> triggerDischarge(String customerId) {
        CareReceiver customer = getCustomer(customerId);
        customer.setStatus("ACTIVE");
        customerRepo.save(customer);

        int restored = 0;
        for (WorkOrder wo : workOrderRepo.findByCustomerId(customerId)) {
            if ("PAUSED_HOSPITAL".equalsIgnoreCase(wo.getStatus())) {
                wo.setStatus("PENDING_DISPATCH");
                workOrderRepo.save(wo);
                restored++;
            }
        }
        auditService.log(customer.getTenantId(), TenantContext.get().userId(),
                "HOSPITAL_FUSE", "RESTORE", "Customer " + customerId + " discharged, restored=" + restored, "SUCCESS");
        return Map.of("customerId", customerId, "status", "ACTIVE", "restoredWorkOrders", restored);
    }

    public List<Assessment> listAssessments() {
        return assessmentRepo.findByTenantId(TenantContext.get().tenantId());
    }

    public Assessment createAssessment(Assessment req) {
        if (req.getId() == null) req.setId("AS-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        req.setTenantId(TenantContext.get().tenantId());
        if (req.getStatus() == null) req.setStatus("PENDING_REVIEW");
        return assessmentRepo.save(req);
    }

    public Assessment deliverAssessment(String id) {
        Assessment a = assessmentRepo.findById(id)
                .orElseThrow(() -> new BusinessException("NOT_FOUND", "评估记录不存在"));
        a.setStatus("DELIVERED");
        a.setDeliveredAt(Instant.now());
        return assessmentRepo.save(a);
    }

    public List<CarePlan> listPlans() {
        return planRepo.findByTenantId(TenantContext.get().tenantId());
    }

    public CarePlan createPlan(CarePlan req) {
        CareReceiver customer = getCustomer(req.getCustomerId());
        List<String> codes = parseCodes(req.getItemsJson());
        if (codes.isEmpty()) {
            throw new BusinessException("EMPTY_PLAN_ITEMS", "护理服务计划必须包含至少一项国家目录项目");
        }
        boolean hasMedical = false;
        for (String code : codes) {
            CatalogItem item = catalogRepo.findByCode(code)
                    .orElseThrow(() -> new BusinessException("INVALID_CATALOG_CODE", "未找到国家36项目录编码：" + code));
            if (Boolean.TRUE.equals(item.getRequiresDoctorOrder())) {
                hasMedical = true;
            }
        }
        if (hasMedical && (isBlank(req.getClinicalIndication()) || isBlank(req.getDoctorOrderRef()))) {
            throw new BusinessException("MEDICAL_ORDER_REQUIRED",
                    "医疗护理类项目必须具备临床指征与有效医嘱（clinicalIndication & doctorOrderRef）");
        }
        if (req.getId() == null) req.setId("PL-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        req.setTenantId(customer.getTenantId());
        req.setOrgId(customer.getOrgId());
        req.setSiteId(customer.getSiteId());
        req.setCustomerName(customer.getName());
        if (req.getSignStatus() == null) req.setSignStatus("DRAFT");
        req.setStatus("THREE_PARTY_SIGNED".equals(req.getSignStatus()) ? "ACTIVE" : "DRAFT");
        return planRepo.save(req);
    }

    public CarePlan signPlanThreeParty(String planId) {
        CarePlan plan = planRepo.findById(planId)
                .orElseThrow(() -> new BusinessException("NOT_FOUND", "护理计划不存在"));
        plan.setSignStatus("THREE_PARTY_SIGNED");
        plan.setStatus("ACTIVE");
        return planRepo.save(plan);
    }

    public List<ContractRecord> listContracts() {
        return contractRepo.findByTenantId(TenantContext.get().tenantId());
    }

    public ContractRecord createContract(ContractRecord req) {
        CareReceiver customer = getCustomer(req.getCustomerId());
        if ("MEDICARE".equalsIgnoreCase(customer.getFundingType())) {
            boolean delivered = assessmentRepo.findByCustomerId(customer.getId()).stream()
                    .anyMatch(a -> "DELIVERED".equalsIgnoreCase(a.getStatus()) || "APPROVED".equalsIgnoreCase(a.getStatus()));
            if (!delivered) {
                throw new BusinessException("ASSESSMENT_NOT_DELIVERED",
                        "合规拦截：失能评估结论正式送达前严禁签订长护险服务协议");
            }
        }
        if (req.getId() == null) req.setId("CT-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        req.setTenantId(customer.getTenantId());
        req.setCustomerName(customer.getName());
        if ("ELECTRONIC".equalsIgnoreCase(req.getSignTrack()) || "DUAL_TRACK".equalsIgnoreCase(req.getSignTrack())) {
            req.setSm3Digest(gmCryptoService.sm3Hex(customer.getId() + ":" + req.getContractType() + ":" + Instant.now()));
        }
        if ("PAPER_QR".equalsIgnoreCase(req.getSignTrack()) || "DUAL_TRACK".equalsIgnoreCase(req.getSignTrack())) {
            if (isBlank(req.getPaperQrCode())) req.setPaperQrCode("QR-" + req.getId());
        }
        return contractRepo.save(req);
    }

    public List<String> parseCodes(String itemsJson) {
        try {
            return objectMapper.readValue(itemsJson, new TypeReference<>() {});
        } catch (Exception e) {
            return Arrays.stream(itemsJson.replace("[", "").replace("]", "").replace("\"", "").split(","))
                    .map(String::trim).filter(s -> !s.isEmpty()).toList();
        }
    }

    private boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
