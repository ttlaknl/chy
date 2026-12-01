package com.longcare.service;

import com.longcare.common.BusinessException;
import com.longcare.common.TenantContext;
import com.longcare.domain.*;
import com.longcare.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;

@Service
public class SettlementAndFinanceService {
    private final MedicareSettlementRepository medicareRepo;
    private final MedicareSettlementItemRepository medicareItemRepo;
    private final CommercialSettlementRepository commercialRepo;
    private final CommercialSettlementItemRepository commercialItemRepo;
    private final WorkOrderRepository workOrderRepo;
    private final WorkOrderItemRepository workOrderItemRepo;
    private final CareReceiverRepository customerRepo;
    private final AccompanyOrderRepository accompanyRepo;
    private final ReconciliationDisputeRepository disputeRepo;
    private final CommissionRuleRepository commissionRuleRepo;
    private final ClearingInstructionRepository clearingRepo;
    private final AuditService auditService;

    public SettlementAndFinanceService(MedicareSettlementRepository medicareRepo,
                                        MedicareSettlementItemRepository medicareItemRepo,
                                        CommercialSettlementRepository commercialRepo,
                                        CommercialSettlementItemRepository commercialItemRepo,
                                        WorkOrderRepository workOrderRepo,
                                        WorkOrderItemRepository workOrderItemRepo,
                                        CareReceiverRepository customerRepo,
                                        AccompanyOrderRepository accompanyRepo,
                                        ReconciliationDisputeRepository disputeRepo,
                                        CommissionRuleRepository commissionRuleRepo,
                                        ClearingInstructionRepository clearingRepo,
                                        AuditService auditService) {
        this.medicareRepo = medicareRepo;
        this.medicareItemRepo = medicareItemRepo;
        this.commercialRepo = commercialRepo;
        this.commercialItemRepo = commercialItemRepo;
        this.workOrderRepo = workOrderRepo;
        this.workOrderItemRepo = workOrderItemRepo;
        this.customerRepo = customerRepo;
        this.accompanyRepo = accompanyRepo;
        this.disputeRepo = disputeRepo;
        this.commissionRuleRepo = commissionRuleRepo;
        this.clearingRepo = clearingRepo;
        this.auditService = auditService;
    }

    public List<MedicareSettlement> listMedicareSettlements() {
        return medicareRepo.findByTenantId(TenantContext.get().tenantId());
    }

    /**
     * 医保基金结算声明式物理入账 (AC-09 / AC-25)：
     * 严禁自费、商保、陪诊、院中陪护订单写入 medicare_settlement。
     */
    @Transactional
    public MedicareSettlement createMedicareSettlement(String billingMonth, List<String> workOrderIds, String policyVersion) {
        if (workOrderIds == null || workOrderIds.isEmpty()) {
            throw new BusinessException("EMPTY_SETTLEMENT", "请选择至少一笔待结算医保工单");
        }
        String tenantId = TenantContext.get().tenantId();
        MedicareSettlement batch = new MedicareSettlement();
        batch.setId("MS-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        batch.setTenantId(tenantId);
        batch.setBatchNo("SB-" + billingMonth.replace("-", "") + "-" + (System.currentTimeMillis() % 100));
        batch.setBillingMonth(billingMonth);
        batch.setPolicyVersion(policyVersion == null ? "v2026.12" : policyVersion);
        batch.setStatus("CONFIRMED");

        BigDecimal total = BigDecimal.ZERO;
        List<MedicareSettlementItem> items = new ArrayList<>();

        for (String orderId : workOrderIds) {
            if (accompanyRepo.findById(orderId).isPresent()) {
                throw new BusinessException("DUAL_LEDGER_VIOLATION",
                        "物理双账套红线拦截：院前陪诊/院中陪护订单严禁进入医保基金结算报文");
            }
            WorkOrder wo = workOrderRepo.findById(orderId)
                    .orElseThrow(() -> new BusinessException("NOT_FOUND", "工单不存在：" + orderId));
            if (!"MEDICARE".equalsIgnoreCase(wo.getFundingType())) {
                throw new BusinessException("DUAL_LEDGER_VIOLATION",
                        "物理双账套红线拦截：非长护险基金工单（" + wo.getFundingType() + "）严禁写入医保结算账套");
            }
            CareReceiver customer = customerRepo.findById(wo.getCustomerId()).orElse(null);
            if (customer != null && "HOSPITALIZED_PAUSED".equalsIgnoreCase(customer.getStatus())) {
                throw new BusinessException("HOSPITAL_MELT_FUSE", "参保人处于住院状态，结算前校验拦截：" + customer.getName());
            }
            if (!"PENDING_SETTLEMENT".equalsIgnoreCase(wo.getStatus())) {
                throw new BusinessException("ORDER_NOT_ELIGIBLE", "工单未通过质控机审，禁止纳入医保申报：" + wo.getOrderNo());
            }

            BigDecimal orderAmt = workOrderItemRepo.findByWorkOrderId(wo.getId()).stream()
                    .map(WorkOrderItem::getUnitPrice)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            if (orderAmt.compareTo(BigDecimal.ZERO) == 0) orderAmt = BigDecimal.valueOf(120.00);

            MedicareSettlementItem mItem = new MedicareSettlementItem();
            mItem.setId("MSI-" + UUID.randomUUID().toString().substring(0, 8));
            mItem.setTenantId(tenantId);
            mItem.setSettlementId(batch.getId());
            mItem.setWorkOrderId(wo.getId());
            mItem.setOrderNo(wo.getOrderNo());
            mItem.setAmount(orderAmt);
            items.add(mItem);

            total = total.add(orderAmt);
            wo.setStatus("SETTLEMENT_LOCKED");
            workOrderRepo.save(wo);
        }

        batch.setTotalAmount(total);
        MedicareSettlement saved = medicareRepo.save(batch);
        medicareItemRepo.saveAll(items);
        auditService.log(tenantId, TenantContext.get().userId(),
                "MEDICARE_SETTLEMENT", "CREATE", "Batch=" + saved.getBatchNo() + ", amount=" + total, "SUCCESS");
        return saved;
    }

    public List<CommercialSettlement> listCommercialSettlements() {
        return commercialRepo.findByTenantId(TenantContext.get().tenantId());
    }

    @Transactional
    public CommercialSettlement createCommercialSettlement(String billingMonth, List<String> orderIds) {
        String tenantId = TenantContext.get().tenantId();
        CommercialSettlement batch = new CommercialSettlement();
        batch.setId("CS-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        batch.setTenantId(tenantId);
        batch.setBatchNo("CB-" + billingMonth.replace("-", "") + "-" + (System.currentTimeMillis() % 100));
        batch.setBillingMonth(billingMonth);
        batch.setStatus("CONFIRMED");

        BigDecimal total = BigDecimal.ZERO;
        List<CommercialSettlementItem> items = new ArrayList<>();
        for (String oid : orderIds) {
            Optional<AccompanyOrder> acc = accompanyRepo.findById(oid);
            if (acc.isPresent()) {
                AccompanyOrder ao = acc.get();
                CommercialSettlementItem ci = new CommercialSettlementItem();
                ci.setId("CSI-" + UUID.randomUUID().toString().substring(0, 8));
                ci.setTenantId(tenantId);
                ci.setSettlementId(batch.getId());
                ci.setSourceOrderId(ao.getId());
                ci.setSourceType(ao.getOrderType());
                ci.setAmount(ao.getAmount());
                items.add(ci);
                total = total.add(ao.getAmount());
                continue;
            }
            WorkOrder wo = workOrderRepo.findById(oid)
                    .orElseThrow(() -> new BusinessException("NOT_FOUND", "商业订单不存在：" + oid));
            if ("MEDICARE".equalsIgnoreCase(wo.getFundingType())) {
                throw new BusinessException("DUAL_LEDGER_VIOLATION", "医保基金工单不可写入商业自费账套");
            }
            BigDecimal amt = workOrderItemRepo.findByWorkOrderId(wo.getId()).stream()
                    .map(WorkOrderItem::getUnitPrice).reduce(BigDecimal.ZERO, BigDecimal::add);
            if (amt.compareTo(BigDecimal.ZERO) == 0) amt = BigDecimal.valueOf(180.00);
            CommercialSettlementItem ci = new CommercialSettlementItem();
            ci.setId("CSI-" + UUID.randomUUID().toString().substring(0, 8));
            ci.setTenantId(tenantId);
            ci.setSettlementId(batch.getId());
            ci.setSourceOrderId(wo.getId());
            ci.setSourceType("SELF_PAY");
            ci.setAmount(amt);
            items.add(ci);
            total = total.add(amt);
        }
        batch.setTotalAmount(total);
        batch.setDistributableMargin(total.multiply(BigDecimal.valueOf(0.35)));
        CommercialSettlement saved = commercialRepo.save(batch);
        commercialItemRepo.saveAll(items);
        return saved;
    }

    public List<ReconciliationDispute> listDisputes() {
        return disputeRepo.findByTenantId(TenantContext.get().tenantId());
    }

    public ReconciliationDispute createDispute(ReconciliationDispute req) {
        if (req.getId() == null) req.setId("DI-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        req.setTenantId(TenantContext.get().tenantId());
        if (req.getCode() == null) req.setCode("DF-" + System.currentTimeMillis() % 100000);
        return disputeRepo.save(req);
    }

    public List<CommissionRule> listCommissionRules() {
        return commissionRuleRepo.findByTenantId(TenantContext.get().tenantId());
    }

    public CommissionRule createCommissionRule(CommissionRule req) {
        String base = req.getBaseType() == null ? "" : req.getBaseType().toUpperCase();
        if (base.contains("MEDICARE") || base.contains("FUND") && !base.contains("NON_FUND")) {
            throw new BusinessException("COMMISSION_BASE_FORBIDDEN",
                    "合规红线拦截：严禁以长护险医保基金结算额作为分润或佣金计算基数");
        }
        if (req.getId() == null) req.setId("CM-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        req.setTenantId(TenantContext.get().tenantId());
        return commissionRuleRepo.save(req);
    }

    public List<ClearingInstruction> listClearingInstructions() {
        return clearingRepo.findByTenantIdOrderByCreatedAtDesc(TenantContext.get().tenantId());
    }

    public ClearingInstruction createClearingInstruction(ClearingInstruction req) {
        if (req.getId() == null) req.setId("CL-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        req.setTenantId(TenantContext.get().tenantId());
        if (req.getInstructionNo() == null) req.setInstructionNo("CI-" + System.currentTimeMillis() % 1000000);
        req.setChannelType("OFFLINE_TRANSITION");
        req.setTaxChannelType("OFFLINE_TAX");
        req.setStatus("GENERATED");
        return clearingRepo.save(req);
    }

    public ClearingInstruction recordOfflinePayment(String id, String bankReceiptNo, String operatorId) {
        if (bankReceiptNo == null || bankReceiptNo.isBlank()) {
            throw new BusinessException("BANK_RECEIPT_REQUIRED", "过渡期线下执行必须录入银行回单或流水号");
        }
        ClearingInstruction ci = clearingRepo.findById(id)
                .orElseThrow(() -> new BusinessException("NOT_FOUND", "清分指令不存在"));
        ci.setBankReceiptNo(bankReceiptNo);
        ci.setOperatorId(operatorId == null ? TenantContext.get().userId() : operatorId);
        ci.setStatus("OFFLINE_EXECUTED");
        return clearingRepo.save(ci);
    }

    public ClearingInstruction confirmFinanceDualReview(String id, String reviewerId) {
        ClearingInstruction ci = clearingRepo.findById(id)
                .orElseThrow(() -> new BusinessException("NOT_FOUND", "清分指令不存在"));
        if (ci.getBankReceiptNo() == null || ci.getBankReceiptNo().isBlank()) {
            throw new BusinessException("BANK_RECEIPT_REQUIRED", "未上传银行回单/流水号，禁止财务复核确认");
        }
        String reviewer = (reviewerId == null || reviewerId.isBlank()) ? TenantContext.get().userId() : reviewerId;
        if (reviewer.equalsIgnoreCase(ci.getOperatorId())) {
            throw new BusinessException("DUAL_REVIEW_SAME_OPERATOR",
                    "过渡期双人复核拦截：经办人（" + ci.getOperatorId() + "）与复核人（" + reviewer + "）不可为同一人");
        }
        ci.setReviewerId(reviewer);
        ci.setStatus("FINANCE_CONFIRMED");
        ClearingInstruction saved = clearingRepo.save(ci);
        auditService.log(ci.getTenantId(), reviewer, "CLEARING", "FINANCE_CONFIRMED",
                "Instruction=" + ci.getInstructionNo() + ", receipt=" + ci.getBankReceiptNo(), "SUCCESS");
        return saved;
    }

    public ClearingInstruction recordTaxProof(String id, String taxProofNo) {
        ClearingInstruction ci = clearingRepo.findById(id)
                .orElseThrow(() -> new BusinessException("NOT_FOUND", "清分指令不存在"));
        ci.setTaxProofNo(taxProofNo);
        ci.setStatus("RECONCILED");
        return clearingRepo.save(ci);
    }
}
