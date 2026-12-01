package com.longcare.service;

import com.longcare.common.BusinessException;
import com.longcare.common.GmCryptoService;
import com.longcare.common.TenantContext;
import com.longcare.domain.*;
import com.longcare.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
public class PromoAndLeadService {
    private static final Set<String> PROHIBITED_COMMISSION_ROLES = Set.of(
            "ASSESSOR", "MEDICARE_OFFICER", "INSURED_SELF"
    );

    private final PromotionMaterialRepository materialRepo;
    private final ChannelVisitLogRepository visitRepo;
    private final LeadRecordRepository leadRepo;
    private final ChannelRepository channelRepo;
    private final CommercialSettlementRepository commercialSettlementRepo;
    private final CatalogAndPolicyService policyService;
    private final GmCryptoService gmCryptoService;
    private final AuditService auditService;

    public PromoAndLeadService(PromotionMaterialRepository materialRepo,
                               ChannelVisitLogRepository visitRepo,
                               LeadRecordRepository leadRepo,
                               ChannelRepository channelRepo,
                               CommercialSettlementRepository commercialSettlementRepo,
                               CatalogAndPolicyService policyService,
                               GmCryptoService gmCryptoService,
                               AuditService auditService) {
        this.materialRepo = materialRepo;
        this.visitRepo = visitRepo;
        this.leadRepo = leadRepo;
        this.channelRepo = channelRepo;
        this.commercialSettlementRepo = commercialSettlementRepo;
        this.policyService = policyService;
        this.gmCryptoService = gmCryptoService;
        this.auditService = auditService;
    }

    public List<PromotionMaterial> listMaterials() {
        return materialRepo.findByTenantId(TenantContext.get().tenantId());
    }

    public PromotionMaterial createMaterial(PromotionMaterial req) {
        String role = req.getPromoterRole() == null ? "SITE_STAFF" : req.getPromoterRole().toUpperCase();
        boolean eligible = req.getCommissionEligible() == null || req.getCommissionEligible();
        if (PROHIBITED_COMMISSION_ROLES.contains(role) && eligible) {
            throw new BusinessException("PROMO_COMMISSION_FORBIDDEN",
                    "合规拦截：评估员/医保经办人员/参保人本人严禁生成可分润推广物料（仅可生成无佣金科普导流码）");
        }
        String code = (req.getShortCode() == null || req.getShortCode().isBlank())
                ? "CHY" + UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase()
                : req.getShortCode();
        req.setMaterialId("MAT-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        req.setShortCode(code);
        req.setTenantId(TenantContext.get().tenantId());
        if (req.getOrgId() == null) req.setOrgId(TenantContext.get().orgId());
        if (req.getSiteId() == null) req.setSiteId(TenantContext.get().siteId());
        if (req.getChannelId() == null || req.getChannelId().isBlank()) {
            throw new BusinessException("CHANNEL_REQUIRED", "渠道ID不能为空");
        }
        req.setPromoterRole(role);
        req.setCommissionEligible(eligible);
        req.setStatus("ACTIVE");
        req.setTargetUrl("/landing/" + code);
        PromotionMaterial saved = materialRepo.save(req);
        auditService.log(saved.getTenantId(), TenantContext.get().userId(),
                "PROMO_MATERIAL", "CREATE", "Created material " + saved.getMaterialId() + " code=" + code, "SUCCESS");
        return saved;
    }

    @Transactional
    public PromotionMaterial freezeMaterial(String materialId) {
        PromotionMaterial m = materialRepo.findById(materialId)
                .orElseThrow(() -> new BusinessException("NOT_FOUND", "推广物料不存在"));
        m.setStatus("FROZEN");
        m.setCommissionEligible(false);
        PromotionMaterial saved = materialRepo.save(m);
        auditService.log(m.getTenantId(), TenantContext.get().userId(),
                "PROMO_MATERIAL", "FREEZE", "Frozen material " + materialId + " (service entry kept, commission stripped)", "SUCCESS");
        return saved;
    }

    @Transactional
    public Map<String, Object> recordVisit(String shortCode, String visitorKey, String touchType) {
        PromotionMaterial m = materialRepo.findByShortCode(shortCode)
                .orElseThrow(() -> new BusinessException("NOT_FOUND", "推广短码不存在"));
        String vk = (visitorKey == null || visitorKey.isBlank()) ? "ANON-" + UUID.randomUUID().toString().substring(0, 8) : visitorKey;
        boolean exists = visitRepo.existsByMaterialIdAndVisitorKey(m.getMaterialId(), vk);
        m.setPvCount((m.getPvCount() == null ? 0L : m.getPvCount()) + 1L);
        if (!exists) {
            m.setUvCount((m.getUvCount() == null ? 0L : m.getUvCount()) + 1L);
        }
        materialRepo.save(m);

        ChannelVisitLog log = new ChannelVisitLog();
        log.setId("VIS-" + UUID.randomUUID().toString().substring(0, 8));
        log.setTenantId(m.getTenantId());
        log.setMaterialId(m.getMaterialId());
        log.setShortCode(shortCode);
        log.setVisitorKey(vk);
        log.setTouchType(touchType == null ? "QR_SCAN" : touchType);
        log.setIsNewVisitor(!exists);
        visitRepo.save(log);

        return Map.of(
                "materialId", m.getMaterialId(),
                "shortCode", m.getShortCode(),
                "landingScene", m.getLandingScene(),
                "materialStatus", m.getStatus(),
                "commissionEligible", m.getCommissionEligible(),
                "pvCount", m.getPvCount(),
                "uvCount", m.getUvCount(),
                "serviceEntryAvailable", true
        );
    }

    @Transactional
    public LeadRecord submitPublicLead(String shortCode, String name, String phone, String idNo, String remark, String overrideMode) {
        if (name == null || name.isBlank() || phone == null || phone.isBlank()) {
            throw new BusinessException("INVALID_LEAD", "姓名与联系电话必填");
        }
        PromotionMaterial m = materialRepo.findByShortCode(shortCode)
                .orElseThrow(() -> new BusinessException("NOT_FOUND", "推广物料不存在"));
        CityPolicy policy = policyService.getActivePolicy(m.getTenantId());
        String mode = (overrideMode != null && !overrideMode.isBlank()) ? overrideMode : policy.getAttributionMode();
        int windowDays = policy.getAttributionWindowDays() == null ? 30 : policy.getAttributionWindowDays();

        String encryptedPhone = gmCryptoService.sm4Encrypt(phone);
        String maskedPhone = gmCryptoService.maskPhone(phone);
        String idHash = (idNo == null || idNo.isBlank()) ? null : gmCryptoService.sm3Hex(idNo);
        Instant now = Instant.now();

        Optional<LeadRecord> existingOpt = leadRepo.findFirstByTenantIdAndPhoneEncrypted(m.getTenantId(), encryptedPhone);
        if (existingOpt.isEmpty() && idHash != null) {
            existingOpt = leadRepo.findFirstByTenantIdAndIdNoHash(m.getTenantId(), idHash);
        }

        boolean frozen = "FROZEN".equalsIgnoreCase(m.getStatus());
        boolean commissionAllowed = !frozen && Boolean.TRUE.equals(m.getCommissionEligible());

        if (existingOpt.isPresent()) {
            LeadRecord existing = existingOpt.get();
            boolean inWindow = existing.getAttributionExpireAt() != null && existing.getAttributionExpireAt().isAfter(now);
            if ("INPATIENT_CONVERSION".equalsIgnoreCase(existing.getSourceType())) {
                auditService.log(m.getTenantId(), "PUBLIC", "PROMO_ATTRIBUTION", "PROTECTED_INPATIENT_LEAD",
                        "Preserved INPATIENT_CONVERSION lead=" + existing.getId(), "SUCCESS");
                return existing;
            }
            if (inWindow && "LAST_TOUCH".equalsIgnoreCase(mode)) {
                existing.setSourceMaterialId(m.getMaterialId());
                existing.setChannelId(m.getChannelId());
                existing.setPromoterId(m.getPromoterId());
                existing.setTouchType(m.getMaterialType());
                existing.setCommissionEligible(commissionAllowed);
                existing.setAttributionExpireAt(now.plus(windowDays, ChronoUnit.DAYS));
                leadRepo.save(existing);
            }
            return existing;
        }

        LeadRecord lead = new LeadRecord();
        lead.setId("L-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        lead.setTenantId(m.getTenantId());
        lead.setOrgId(m.getOrgId());
        lead.setSiteId(m.getSiteId());
        lead.setName(name);
        lead.setPhoneEncrypted(encryptedPhone);
        lead.setPhoneMasked(maskedPhone);
        lead.setIdNoHash(idHash);
        lead.setSourceType("PROMO_QR");
        lead.setSourceMaterialId(m.getMaterialId());
        lead.setTouchType(m.getMaterialType());
        lead.setChannelId(m.getChannelId());
        lead.setPromoterId(m.getPromoterId());
        lead.setCommissionEligible(commissionAllowed);
        lead.setAttributionExpireAt(now.plus(windowDays, ChronoUnit.DAYS));
        lead.setStage("QUALIFIED");
        lead.setRemark(remark);
        LeadRecord saved = leadRepo.save(lead);

        if (frozen) {
            auditService.log(m.getTenantId(), "PUBLIC", "PROMO_ATTRIBUTION", "FROZEN_MATERIAL_LEAD",
                    "Lead " + saved.getId() + " submitted via frozen material " + m.getMaterialId() + "; commission stripped", "SUCCESS");
        }
        return saved;
    }

    public Map<String, Object> getFunnelStats() {
        String tenantId = TenantContext.get().tenantId();
        List<PromotionMaterial> materials = materialRepo.findByTenantId(tenantId);
        List<LeadRecord> leads = leadRepo.findByTenantId(tenantId);
        List<CommercialSettlement> commercial = commercialSettlementRepo.findByTenantId(tenantId);
        Map<String, BigDecimal> channelRates = new HashMap<>();
        for (Channel ch : channelRepo.findByTenantId(tenantId)) {
            channelRates.put(ch.getId(), ch.getCommissionRate() == null ? BigDecimal.ZERO : ch.getCommissionRate());
        }

        long totalPv = materials.stream().mapToLong(m -> m.getPvCount() == null ? 0 : m.getPvCount()).sum();
        long totalUv = materials.stream().mapToLong(m -> m.getUvCount() == null ? 0 : m.getUvCount()).sum();
        long totalContracted = leads.stream().filter(l -> "CONTRACTED".equalsIgnoreCase(l.getStage())).count();
        BigDecimal totalMargin = commercial.stream()
                .map(c -> c.getDistributableMargin() == null ? BigDecimal.ZERO : c.getDistributableMargin())
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        List<Map<String, Object>> byMaterial = new ArrayList<>();
        for (PromotionMaterial m : materials) {
            long matLeads = leads.stream().filter(l -> m.getMaterialId().equals(l.getSourceMaterialId())).count();
            long contracted = leads.stream().filter(l -> m.getMaterialId().equals(l.getSourceMaterialId()) && "CONTRACTED".equalsIgnoreCase(l.getStage())).count();
            BigDecimal estCommission = BigDecimal.ZERO;
            if (Boolean.TRUE.equals(m.getCommissionEligible()) && totalContracted > 0 && contracted > 0) {
                BigDecimal rate = channelRates.getOrDefault(m.getChannelId(), BigDecimal.ZERO);
                BigDecimal share = BigDecimal.valueOf(contracted).divide(BigDecimal.valueOf(totalContracted), 4, RoundingMode.HALF_UP);
                estCommission = totalMargin.multiply(share).multiply(rate).setScale(2, RoundingMode.HALF_UP);
            }
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("materialId", m.getMaterialId());
            row.put("shortCode", m.getShortCode());
            row.put("promoterName", m.getPromoterName());
            row.put("landingScene", m.getLandingScene());
            row.put("status", m.getStatus());
            row.put("commissionEligible", m.getCommissionEligible());
            row.put("pv", m.getPvCount());
            row.put("uv", m.getUvCount());
            row.put("leads", matLeads);
            row.put("contracted", contracted);
            row.put("estimatedCommission", estCommission);
            byMaterial.add(row);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("totalPv", totalPv);
        result.put("totalUv", totalUv);
        result.put("totalLeads", leads.size());
        result.put("assessedLeads", leads.stream().filter(l -> List.of("ASSESSING", "CONTRACTED").contains(l.getStage())).count());
        result.put("contractedLeads", totalContracted);
        result.put("distributableMargin", totalMargin);
        result.put("materials", byMaterial);
        result.put("byChannel", aggregateDimension(byMaterial, materials, m -> m.getChannelId(), "channelId"));
        result.put("byOrg", aggregateDimension(byMaterial, materials, m -> m.getOrgId(), "orgId"));
        result.put("bySite", aggregateDimension(byMaterial, materials, m -> m.getSiteId(), "siteId"));
        result.put("byPromoter", aggregateDimension(byMaterial, materials, m -> m.getPromoterName(), "promoterName"));
        return result;
    }

    private List<Map<String, Object>> aggregateDimension(
            List<Map<String, Object>> byMaterial,
            List<PromotionMaterial> materials,
            java.util.function.Function<PromotionMaterial, String> keyFn,
            String dimKey) {
        Map<String, PromotionMaterial> matMap = new HashMap<>();
        for (PromotionMaterial m : materials) matMap.put(m.getMaterialId(), m);
        Map<String, Map<String, Object>> agg = new LinkedHashMap<>();
        for (Map<String, Object> row : byMaterial) {
            PromotionMaterial m = matMap.get(String.valueOf(row.get("materialId")));
            String key = m == null ? "UNKNOWN" : String.valueOf(keyFn.apply(m));
            Map<String, Object> bucket = agg.computeIfAbsent(key, k -> {
                Map<String, Object> b = new LinkedHashMap<>();
                b.put(dimKey, k);
                b.put("materialCount", 0);
                b.put("pv", 0L);
                b.put("uv", 0L);
                b.put("leads", 0L);
                b.put("contracted", 0L);
                b.put("estimatedCommission", BigDecimal.ZERO);
                return b;
            });
            bucket.put("materialCount", ((Integer) bucket.get("materialCount")) + 1);
            bucket.put("pv", ((Long) bucket.get("pv")) + ((Number) row.get("pv")).longValue());
            bucket.put("uv", ((Long) bucket.get("uv")) + ((Number) row.get("uv")).longValue());
            bucket.put("leads", ((Long) bucket.get("leads")) + ((Number) row.get("leads")).longValue());
            bucket.put("contracted", ((Long) bucket.get("contracted")) + ((Number) row.get("contracted")).longValue());
            bucket.put("estimatedCommission", ((BigDecimal) bucket.get("estimatedCommission")).add((BigDecimal) row.get("estimatedCommission")));
        }
        return new ArrayList<>(agg.values());
    }
}
