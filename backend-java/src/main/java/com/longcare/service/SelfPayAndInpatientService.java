package com.longcare.service;

import com.longcare.common.BusinessException;
import com.longcare.common.TenantContext;
import com.longcare.domain.*;
import com.longcare.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
public class SelfPayAndInpatientService {
    private final SelfPayItemRepository selfPayRepo;
    private final AccompanyOrderRepository accompanyRepo;
    private final BedsideHandoverRepository handoverRepo;
    private final LeadRecordRepository leadRepo;
    private final CareReceiverRepository customerRepo;
    private final AuditService auditService;

    public SelfPayAndInpatientService(SelfPayItemRepository selfPayRepo,
                                      AccompanyOrderRepository accompanyRepo,
                                      BedsideHandoverRepository handoverRepo,
                                      LeadRecordRepository leadRepo,
                                      CareReceiverRepository customerRepo,
                                      AuditService auditService) {
        this.selfPayRepo = selfPayRepo;
        this.accompanyRepo = accompanyRepo;
        this.handoverRepo = handoverRepo;
        this.leadRepo = leadRepo;
        this.customerRepo = customerRepo;
        this.auditService = auditService;
    }

    public List<SelfPayItem> listSelfPayItems(String siteCode) {
        List<SelfPayItem> all = selfPayRepo.findByTenantId(TenantContext.get().tenantId());
        if (siteCode == null || siteCode.isBlank() || "HQ".equalsIgnoreCase(siteCode) || "ALL".equalsIgnoreCase(siteCode)) {
            return all;
        }
        return all.stream()
                .filter(i -> "HQ".equalsIgnoreCase(i.getScope()) || siteCode.equalsIgnoreCase(i.getSiteCode()))
                .toList();
    }

    public List<SelfPayItem> getPublicPriceList(String siteCode) {
        String tenantId = TenantContext.get().tenantId();
        return selfPayRepo.findByTenantId(tenantId).stream()
                .filter(i -> "ACTIVE".equalsIgnoreCase(i.getStatus()))
                .filter(i -> "HQ".equalsIgnoreCase(i.getScope())
                        || (siteCode != null && siteCode.equalsIgnoreCase(i.getSiteCode())))
                .toList();
    }

    public SelfPayItem createSelfPayItem(SelfPayItem req) {
        TenantContext.TenantInfo ctx = TenantContext.get();
        String scope = req.getScope() == null ? (ctx.isPlatformOrHq() ? "HQ" : "SITE") : req.getScope().toUpperCase();
        if ("HQ".equals(scope) && !ctx.isPlatformOrHq()) {
            throw new BusinessException("HQ_ITEM_IMMUTABLE", "权限拦截：分站不可创建或修改总部（HQ-）自费项目");
        }
        if (selfPayRepo.existsByTenantIdAndName(ctx.tenantId(), req.getName())) {
            throw new BusinessException("DUPLICATE_SELF_PAY_NAME", "校验拦截：自费项目名称不可与总部或现有项目重名");
        }
        if (req.getPrice() != null && req.getMinPrice() != null && req.getPrice().compareTo(req.getMinPrice()) < 0) {
            throw new BusinessException("PRICE_OUT_OF_BOUNDS", "价格低于允许下限");
        }
        if (req.getPrice() != null && req.getMaxPrice() != null && req.getPrice().compareTo(req.getMaxPrice()) > 0) {
            throw new BusinessException("PRICE_OUT_OF_BOUNDS", "价格突破允许上限");
        }
        String siteCode = "HQ".equals(scope) ? "HQ" : (req.getSiteCode() == null ? ctx.siteId() : req.getSiteCode().toUpperCase());
        String suffix = String.valueOf(System.currentTimeMillis() % 10000);
        String code = "HQ".equals(scope) ? "HQ-" + suffix : "SITE-" + siteCode + "-" + suffix;

        if (req.getId() == null) req.setId("SP-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        req.setTenantId(ctx.tenantId());
        req.setScope(scope);
        req.setSiteCode(siteCode);
        req.setItemCode(code);
        return selfPayRepo.save(req);
    }

    public SelfPayItem updateSelfPayPrice(String id, java.math.BigDecimal newPrice) {
        TenantContext.TenantInfo ctx = TenantContext.get();
        SelfPayItem item = selfPayRepo.findById(id)
                .orElseThrow(() -> new BusinessException("NOT_FOUND", "自费项目不存在"));
        if ("HQ".equalsIgnoreCase(item.getScope()) && !ctx.isPlatformOrHq()) {
            throw new BusinessException("HQ_ITEM_IMMUTABLE", "合规拦截：总部（HQ-）自费项目全租户统一价，分站不可改价");
        }
        if (item.getMinPrice() != null && newPrice.compareTo(item.getMinPrice()) < 0
                || item.getMaxPrice() != null && newPrice.compareTo(item.getMaxPrice()) > 0) {
            throw new BusinessException("PRICE_OUT_OF_BOUNDS", "修改价格超出允许区间");
        }
        item.setPrice(newPrice);
        return selfPayRepo.save(item);
    }

    public List<AccompanyOrder> listAccompanyOrders() {
        return accompanyRepo.findByTenantId(TenantContext.get().tenantId());
    }

    public AccompanyOrder createAccompanyOrder(AccompanyOrder req) {
        if (req.getId() == null) req.setId("AC-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        req.setTenantId(TenantContext.get().tenantId());
        if (req.getOrgId() == null) req.setOrgId(TenantContext.get().orgId());
        if (req.getSiteId() == null) req.setSiteId(TenantContext.get().siteId());
        if (req.getOrderNo() == null) req.setOrderNo(("PRE_ACCOMPANY".equals(req.getOrderType()) ? "AC-" : "IP-") + System.currentTimeMillis() % 100000);
        req.setFundingType("COMMERCIAL");
        return accompanyRepo.save(req);
    }

    public List<BedsideHandover> listHandovers() {
        return handoverRepo.findByTenantId(TenantContext.get().tenantId());
    }

    public BedsideHandover createHandover(BedsideHandover req) {
        if (req.getId() == null) req.setId("HO-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        req.setTenantId(TenantContext.get().tenantId());
        req.setStatus("PENDING");
        req.setFromConfirmed(true);
        req.setToConfirmed(false);
        return handoverRepo.save(req);
    }

    public BedsideHandover confirmHandover(String handoverId) {
        BedsideHandover ho = handoverRepo.findById(handoverId)
                .orElseThrow(() -> new BusinessException("NOT_FOUND", "交接班记录不存在"));
        ho.setFromConfirmed(true);
        ho.setToConfirmed(true);
        ho.setStatus("CONFIRMED");
        ho.setConfirmedAt(Instant.now());
        return handoverRepo.save(ho);
    }

    public Map<String, Object> checkInNextShift(String orderId, String staffId) {
        AccompanyOrder order = accompanyRepo.findById(orderId)
                .orElseThrow(() -> new BusinessException("NOT_FOUND", "院中陪护订单不存在"));
        List<BedsideHandover> handovers = handoverRepo.findByAccompanyOrderId(orderId);
        if (!handovers.isEmpty()) {
            BedsideHandover latest = handovers.get(handovers.size() - 1);
            if (!"CONFIRMED".equalsIgnoreCase(latest.getStatus())
                    || !Boolean.TRUE.equals(latest.getFromConfirmed())
                    || !Boolean.TRUE.equals(latest.getToConfirmed())) {
                throw new BusinessException("HANDOVER_NOT_CONFIRMED",
                        "院中换班阻断：上一班次交接清单尚未完成双方电子确认，禁止下一班次签到");
            }
        }
        order.setActiveStaffId(staffId);
        order.setStatus("IN_PROGRESS");
        accompanyRepo.save(order);
        return Map.of("orderId", orderId, "activeStaffId", staffId, "status", "IN_PROGRESS");
    }

    @Transactional
    public List<LeadRecord> triggerDischargeConversion() {
        String tenantId = TenantContext.get().tenantId();
        LocalDate threshold = LocalDate.now().plusDays(7);
        List<LeadRecord> created = new ArrayList<>();
        for (AccompanyOrder order : accompanyRepo.findByTenantId(tenantId)) {
            if (!Boolean.TRUE.equals(order.getConversionTriggered())
                    && order.getExpectedDischargeDate() != null
                    && !order.getExpectedDischargeDate().isAfter(threshold)) {
                CareReceiver customer = customerRepo.findById(order.getCustomerId())
                        .orElseThrow(() -> new BusinessException("CUSTOMER_NOT_FOUND",
                                "院中订单关联客户档案不存在：" + order.getCustomerId()));
                if (customer.getPhoneEncrypted() == null || customer.getPhoneEncrypted().isBlank()) {
                    throw new BusinessException("CUSTOMER_PHONE_MISSING",
                            "客户档案缺少加密联系电话，无法自动生成转化线索：" + customer.getId());
                }

                LeadRecord lead = new LeadRecord();
                lead.setId("L-IP-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
                lead.setTenantId(tenantId);
                lead.setOrgId(order.getOrgId());
                lead.setSiteId(order.getSiteId());
                lead.setName(customer.getName());
                lead.setPhoneEncrypted(customer.getPhoneEncrypted());
                lead.setPhoneMasked(customer.getPhoneMasked());
                lead.setSourceType("INPATIENT_CONVERSION");
                lead.setTouchType("INPATIENT_FOLLOWUP");
                lead.setCommissionEligible(false);
                lead.setAttributionExpireAt(Instant.now().plus(30, ChronoUnit.DAYS));
                lead.setStage("QUALIFIED");
                lead.setRemark("出院前7天自动转化线索（来源订单：" + order.getOrderNo() + "）");
                created.add(leadRepo.save(lead));

                order.setConversionTriggered(true);
                accompanyRepo.save(order);
                auditService.log(tenantId, TenantContext.get().userId(), "INPATIENT_CONVERSION",
                        "AUTO_LEAD", "Generated lead " + lead.getId() + " from " + order.getOrderNo(), "SUCCESS");
            }
        }
        return created;
    }
}
