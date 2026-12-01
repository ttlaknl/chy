package com.longcare.service;

import com.longcare.common.BusinessException;
import com.longcare.common.TenantContext;
import com.longcare.domain.CatalogItem;
import com.longcare.domain.CatalogMapping;
import com.longcare.domain.CityPolicy;
import com.longcare.repository.CatalogItemRepository;
import com.longcare.repository.CatalogMappingRepository;
import com.longcare.repository.CityPolicyRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class CatalogAndPolicyService {
    private static final Set<String> PROHIBITED_NON_STANDARD_NAMES = Set.of("鼻饲护理", "静脉输液", "肌肉注射");

    private final CatalogItemRepository catalogRepo;
    private final CatalogMappingRepository mappingRepo;
    private final CityPolicyRepository policyRepo;
    private final AuditService auditService;

    public CatalogAndPolicyService(CatalogItemRepository catalogRepo,
                                   CatalogMappingRepository mappingRepo,
                                   CityPolicyRepository policyRepo,
                                   AuditService auditService) {
        this.catalogRepo = catalogRepo;
        this.mappingRepo = mappingRepo;
        this.policyRepo = policyRepo;
        this.auditService = auditService;
    }

    public List<CatalogItem> listCatalog() {
        return catalogRepo.findAll();
    }

    public CatalogItem createCatalogItem(CatalogItem item) {
        if (item.getName() == null || PROHIBITED_NON_STANDARD_NAMES.stream().anyMatch(p -> item.getName().contains(p))) {
            throw new BusinessException("NON_STANDARD_CATALOG_ITEM",
                    "目录校验拦截：禁止录入国家36项以外的非标准项目（如" + item.getName() + "）");
        }
        if (catalogRepo.findByCode(item.getCode()).isPresent()) {
            throw new BusinessException("DUPLICATE_CATALOG_CODE", "目录编码已存在：" + item.getCode());
        }
        if (item.getId() == null) item.setId("CAT-" + UUID.randomUUID().toString().substring(0, 8));
        CatalogItem saved = catalogRepo.save(item);
        auditService.log(TenantContext.get().tenantId(), TenantContext.get().userId(),
                "CATALOG", "CREATE", "Created catalog " + saved.getCode(), "SUCCESS");
        return saved;
    }

    public CatalogItem updateCatalogPrice(String id, java.math.BigDecimal newPrice) {
        CatalogItem item = catalogRepo.findById(id)
                .orElseThrow(() -> new BusinessException("NOT_FOUND", "目录项目不存在"));
        item.setReferencePrice(newPrice);
        CatalogItem saved = catalogRepo.save(item);
        auditService.log(TenantContext.get().tenantId(), TenantContext.get().userId(),
                "CATALOG", "UPDATE_PRICE", "Updated " + saved.getCode() + " price=" + newPrice, "SUCCESS");
        return saved;
    }

    public List<CatalogMapping> listMappings() {
        return mappingRepo.findByTenantId(TenantContext.get().tenantId());
    }

    public CatalogMapping createMapping(CatalogMapping req) {
        CatalogItem target = catalogRepo.findByCode(req.getNationalCode())
                .orElseThrow(() -> new BusinessException("INVALID_NATIONAL_CODE",
                        "映射失败：目标国家36项标准编码不存在：" + req.getNationalCode()));
        if (req.getId() == null) req.setId("MAP-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        req.setTenantId(TenantContext.get().tenantId());
        req.setNationalName(target.getName());
        return mappingRepo.save(req);
    }

    public List<CityPolicy> listPolicies() {
        return policyRepo.findByTenantId(TenantContext.get().tenantId());
    }

    public CityPolicy getActivePolicy(String tenantId) {
        return policyRepo.findFirstByTenantIdAndStatusOrderByIdAsc(tenantId, "ACTIVE")
                .orElseThrow(() -> new BusinessException("CITY_POLICY_NOT_FOUND",
                        "未在数据库中配置有效的统筹区规则（city_policy），请先完成规则配置"));
    }

    public CityPolicy savePolicy(CityPolicy req) {
        if (req.getCityName() != null && req.getCityName().contains("湖北") && req.getArchiveRetentionYears() != null && req.getArchiveRetentionYears() < 15) {
            throw new BusinessException("RETENTION_POLICY_VIOLATION", "湖北定点机构业务档案留存年限不得少于 15 年");
        }
        if (req.getVideoRetentionDays() != null && req.getVideoRetentionDays() < 1) {
            throw new BusinessException("INVALID_VIDEO_RETENTION", "视频监控留存天数必须大于 0");
        }
        if (req.getId() == null) req.setId("POL-" + UUID.randomUUID().toString().substring(0, 8));
        req.setTenantId(TenantContext.get().tenantId());
        CityPolicy saved = policyRepo.save(req);
        auditService.log(saved.getTenantId(), TenantContext.get().userId(),
                "CITY_POLICY", "UPSERT",
                "city=" + saved.getCityName() + ", archiveYears=" + saved.getArchiveRetentionYears()
                        + ", videoDays=" + saved.getVideoRetentionDays() + ", version=" + saved.getPolicyVersion(),
                "SUCCESS");
        return saved;
    }
}
