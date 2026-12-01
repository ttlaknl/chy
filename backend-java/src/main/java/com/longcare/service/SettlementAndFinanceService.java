package com.longcare.service;

import com.longcare.common.BusinessException;
import com.longcare.common.TenantContext;
import com.longcare.domain.*;
import com.longcare.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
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
    private final CommissionBillRepository commissionBillRepo;
    private final LeadRecordRepository leadRepo;
    private final ChannelRepository channelRepo;
    private final PromotionMaterialRepository promoRepo;
    private final QcAlertRepository qcAlertRepo;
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
                                        CommissionBillRepository commissionBillRepo,
                                        LeadRecordRepository leadRepo,
                                        ChannelRepository channelRepo,
                                        PromotionMaterialRepository promoRepo,
                                        QcAlertRepository qcAlertRepo,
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
        this.commissionBillRepo = commissionBillRepo;
        this.leadRepo = leadRepo;
        this.channelRepo = channelRepo;
        this.promoRepo = promoRepo;
        this.qcAlertRepo = qcAlertRepo;
        this.clearingRepo = clearingRepo;
        this.auditService = auditService;
    }

    public List<MedicareSettlement> listMedicareSettlements() {
        return medicareRepo.findByTenantId(TenantContext.get().tenantId());
    }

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

            List<WorkOrderItem> woItems = workOrderItemRepo.findByWorkOrderId(wo.getId());
            if (woItems.isEmpty()) {
                throw new BusinessException("WORK_ORDER_ITEMS_MISSING", "工单缺少执行期快照明细，禁止医保结算：" + wo.getOrderNo());
            }
            BigDecimal orderAmt = woItems.stream()
                    .map(WorkOrderItem::getUnitPrice)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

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
            List<WorkOrderItem> woItems = workOrderItemRepo.findByWorkOrderId(wo.getId());
            if (woItems.isEmpty()) {
                throw new BusinessException("WORK_ORDER_ITEMS_MISSING", "商业工单缺少执行期明细：" + wo.getOrderNo());
            }
            BigDecimal amt = woItems.stream()
                    .map(WorkOrderItem::getUnitPrice).reduce(BigDecimal.ZERO, BigDecimal::add);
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

    /**
     * 日终自动对账 (AC-11)：比对医保申报批次与明细总额、异常整改工单，自动生成差异工单。
     */
    @Transactional
    public List<ReconciliationDispute> runDailyReconciliation() {
        String tenantId = TenantContext.get().tenantId();
        List<ReconciliationDispute> created = new ArrayList<>();
        for (MedicareSettlement ms : medicareRepo.findByTenantId(tenantId)) {
            List<MedicareSettlementItem> items = medicareItemRepo.findBySettlementId(ms.getId());
            BigDecimal itemsSum = items.stream().map(MedicareSettlementItem::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
            if (!items.isEmpty() && itemsSum.compareTo(ms.getTotalAmount()) != 0) {
                ReconciliationDispute d = new ReconciliationDispute();
                d.setId("DI-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
                d.setTenantId(tenantId);
                d.setCode("DF-" + System.currentTimeMillis() % 100000);
                d.setDisputeType("金额差异");
                d.setAmount(ms.getTotalAmount().subtract(itemsSum).abs());
                d.setOwnerName("财务对账专员");
                d.setReason("日终对账发现批次 " + ms.getBatchNo() + " 与明细合计不一致");
                d.setStatus("OPEN");
                created.add(disputeRepo.save(d));
            }
        }
        for (WorkOrder wo : workOrderRepo.findByTenantId(tenantId)) {
            if ("MEDICARE".equalsIgnoreCase(wo.getFundingType())
                    && ("QC_RECTIFYING".equalsIgnoreCase(wo.getStatus()) || "PAUSED_HOSPITAL".equalsIgnoreCase(wo.getStatus()))) {
                boolean exists = disputeRepo.findByTenantId(tenantId).stream()
                        .anyMatch(d -> d.getReason() != null && d.getReason().contains(wo.getOrderNo()));
                if (!exists) {
                    BigDecimal amt = workOrderItemRepo.findByWorkOrderId(wo.getId()).stream()
                            .map(WorkOrderItem::getUnitPrice).reduce(BigDecimal.ZERO, BigDecimal::add);
                    ReconciliationDispute d = new ReconciliationDispute();
                    d.setId("DI-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
                    d.setTenantId(tenantId);
                    d.setCode("DF-" + System.currentTimeMillis() % 100000);
                    d.setDisputeType("异常工单差异");
                    d.setAmount(amt);
                    d.setOwnerName("质控-王");
                    d.setReason("日终对账巡检工单 " + wo.getOrderNo() + " 状态为 " + wo.getStatus());
                    d.setStatus("OPEN");
                    created.add(disputeRepo.save(d));
                }
            }
        }
        auditService.log(tenantId, TenantContext.get().userId(),
                "RECONCILIATION", "DAILY_RUN", "Generated disputes=" + created.size(), "SUCCESS");
        return created;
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

    public ReconciliationDispute appealDispute(String id, String reason) {
        ReconciliationDispute d = disputeRepo.findById(id)
                .orElseThrow(() -> new BusinessException("NOT_FOUND", "差异单不存在"));
        d.setStatus("APPEALING");
        if (reason != null && !reason.isBlank()) d.setReason(reason);
        return disputeRepo.save(d);
    }

    public ReconciliationDispute closeDispute(String id) {
        ReconciliationDispute d = disputeRepo.findById(id)
                .orElseThrow(() -> new BusinessException("NOT_FOUND", "差异单不存在"));
        d.setStatus("CLOSED");
        return disputeRepo.save(d);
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

    public List<CommissionBill> listCommissionBills() {
        return commissionBillRepo.findByTenantIdOrderByCreatedAtDesc(TenantContext.get().tenantId());
    }

    /**
     * 基于商业账可分配毛利生成分润账单（AC-10），严禁基金进入分润基数，自动叠加质控扣减。
     */
    @Transactional
    public List<CommissionBill> generateCommissionBills(String billingMonth) {
        String tenantId = TenantContext.get().tenantId();
        List<CommercialSettlement> commercials = commercialRepo.findByTenantId(tenantId).stream()
                .filter(c -> billingMonth == null || billingMonth.isBlank() || billingMonth.equals(c.getBillingMonth()))
                .toList();
        if (commercials.isEmpty()) {
            throw new BusinessException("COMMERCIAL_SETTLEMENT_NOT_FOUND", "当前账期无商业账套可分配毛利记录");
        }
        CommercialSettlement source = commercials.get(0);
        BigDecimal totalMargin = commercials.stream()
                .map(CommercialSettlement::getDistributableMargin)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<String, BigDecimal> channelRateMap = new HashMap<>();
        for (Channel ch : channelRepo.findByTenantId(tenantId)) {
            channelRateMap.put(ch.getId(), ch.getCommissionRate());
        }
        Map<String, PromotionMaterial> matMap = new HashMap<>();
        for (PromotionMaterial pm : promoRepo.findByTenantId(tenantId)) {
            matMap.put(pm.getMaterialId(), pm);
        }
        long openAlerts = qcAlertRepo.findByTenantIdOrderByCreatedAtDesc(tenantId).stream()
                .filter(a -> "OPEN".equalsIgnoreCase(a.getStatus()))
                .count();
        BigDecimal qualityDeduction = BigDecimal.valueOf(openAlerts * 20.0);

        List<LeadRecord> eligibleLeads = leadRepo.findByTenantId(tenantId).stream()
                .filter(l -> Boolean.TRUE.equals(l.getCommissionEligible()))
                .filter(l -> l.getSourceMaterialId() != null && matMap.containsKey(l.getSourceMaterialId()))
                .filter(l -> !"FROZEN".equalsIgnoreCase(matMap.get(l.getSourceMaterialId()).getStatus()))
                .toList();

        List<CommissionBill> generated = new ArrayList<>();
        if (eligibleLeads.isEmpty()) return generated;
        BigDecimal shareEach = totalMargin.divide(BigDecimal.valueOf(eligibleLeads.size()), 2, RoundingMode.HALF_UP);

        for (LeadRecord lead : eligibleLeads) {
            PromotionMaterial pm = matMap.get(lead.getSourceMaterialId());
            BigDecimal rate = channelRateMap.getOrDefault(pm.getChannelId(), BigDecimal.valueOf(0.08));
            BigDecimal gross = shareEach.multiply(rate).setScale(2, RoundingMode.HALF_UP);
            BigDecimal payable = gross.subtract(qualityDeduction).max(BigDecimal.ZERO);

            CommissionBill bill = new CommissionBill();
            bill.setId("CBILL-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
            bill.setTenantId(tenantId);
            bill.setBillNo("CB-" + System.currentTimeMillis() % 100000 + "-" + generated.size());
            bill.setBillingMonth(source.getBillingMonth());
            bill.setChannelId(pm.getChannelId());
            bill.setPromoterId(pm.getPromoterId());
            bill.setPromoterName(pm.getPromoterName());
            bill.setSourceCommercialSettlementId(source.getId());
            bill.setDistributableMargin(shareEach);
            bill.setCommissionRate(rate);
            bill.setQualityDeduction(qualityDeduction);
            bill.setPayableAmount(payable);
            bill.setStatus("CONFIRMED");
            generated.add(commissionBillRepo.save(bill));
        }
        return generated;
    }

    @Transactional
    public ClearingInstruction convertBillToClearing(String billId) {
        CommissionBill bill = commissionBillRepo.findById(billId)
                .orElseThrow(() -> new BusinessException("NOT_FOUND", "分润账单不存在"));
        ClearingInstruction ci = new ClearingInstruction();
        ci.setPayeeName(bill.getPromoterName());
        ci.setAmount(bill.getPayableAmount());
        ci.setRemark("来自非基金分润账单 " + bill.getBillNo());
        ClearingInstruction saved = createClearingInstruction(ci);
        bill.setClearingInstructionId(saved.getId());
        bill.setStatus("CLEARED");
        commissionBillRepo.save(bill);
        return saved;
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
