package com.longcare.controller;

import com.longcare.common.ApiResponse;
import com.longcare.domain.*;
import com.longcare.service.CatalogAndPolicyService;
import com.longcare.service.StaffAndCertService;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class CatalogPolicyStaffController {
    private final CatalogAndPolicyService catalogPolicyService;
    private final StaffAndCertService staffCertService;

    public CatalogPolicyStaffController(CatalogAndPolicyService catalogPolicyService,
                                        StaffAndCertService staffCertService) {
        this.catalogPolicyService = catalogPolicyService;
        this.staffCertService = staffCertService;
    }

    @GetMapping("/catalog/items")
    public ApiResponse<List<CatalogItem>> listCatalog() {
        return ApiResponse.ok(catalogPolicyService.listCatalog());
    }

    @PostMapping("/catalog/items")
    public ApiResponse<CatalogItem> createCatalogItem(@RequestBody CatalogItem item) {
        return ApiResponse.ok(catalogPolicyService.createCatalogItem(item));
    }

    @PatchMapping("/catalog/items/{id}/price")
    public ApiResponse<CatalogItem> updateCatalogPrice(@PathVariable String id, @RequestBody Map<String, BigDecimal> body) {
        return ApiResponse.ok(catalogPolicyService.updateCatalogPrice(id, body.get("referencePrice")));
    }

    @GetMapping("/catalog/mappings")
    public ApiResponse<List<CatalogMapping>> listMappings() {
        return ApiResponse.ok(catalogPolicyService.listMappings());
    }

    @PostMapping("/catalog/mappings")
    public ApiResponse<CatalogMapping> createMapping(@RequestBody CatalogMapping req) {
        return ApiResponse.ok(catalogPolicyService.createMapping(req));
    }

    @GetMapping("/policies")
    public ApiResponse<List<CityPolicy>> listPolicies() {
        return ApiResponse.ok(catalogPolicyService.listPolicies());
    }

    @PostMapping("/policies")
    public ApiResponse<CityPolicy> savePolicy(@RequestBody CityPolicy policy) {
        return ApiResponse.ok(catalogPolicyService.savePolicy(policy));
    }

    @PutMapping("/policies/{id}")
    public ApiResponse<CityPolicy> updatePolicy(@PathVariable String id, @RequestBody CityPolicy policy) {
        policy.setId(id);
        return ApiResponse.ok(catalogPolicyService.savePolicy(policy));
    }

    @GetMapping("/staff")
    public ApiResponse<List<Staff>> listStaff() {
        return ApiResponse.ok(staffCertService.listStaff());
    }

    @PostMapping("/staff")
    public ApiResponse<Staff> createStaff(@RequestBody Map<String, Object> body) {
        Staff s = new Staff();
        s.setName((String) body.get("name"));
        s.setRoleType((String) body.getOrDefault("roleType", "CAREGIVER"));
        s.setOrgId((String) body.get("orgId"));
        s.setSiteId((String) body.get("siteId"));
        s.setPhoneEncrypted((String) body.get("phone"));
        String secondaryRole = (String) body.get("secondaryRole");
        return ApiResponse.ok(staffCertService.createStaff(s, secondaryRole));
    }

    @PostMapping("/staff/{id}/recalc")
    public ApiResponse<Staff> recalcStaff(@PathVariable String id) {
        return ApiResponse.ok(staffCertService.recalculateFromDb(id, null));
    }

    @GetMapping("/staff/{id}/score-history")
    public ApiResponse<List<StaffScoreHistory>> scoreHistory(@PathVariable String id) {
        return ApiResponse.ok(staffCertService.listScoreHistory(id));
    }

    @GetMapping("/staff/score-history")
    public ApiResponse<List<StaffScoreHistory>> allScoreHistory() {
        return ApiResponse.ok(staffCertService.listAllScoreHistory());
    }

    @GetMapping("/staff/level-rules")
    public ApiResponse<List<StaffLevelRule>> listLevelRules() {
        return ApiResponse.ok(staffCertService.listLevelRules());
    }

    @PostMapping("/staff/level-rules")
    public ApiResponse<StaffLevelRule> saveLevelRule(@RequestBody StaffLevelRule rule) {
        return ApiResponse.ok(staffCertService.saveLevelRule(rule));
    }

    @GetMapping("/certifications")
    public ApiResponse<List<StaffCertification>> listCertifications() {
        return ApiResponse.ok(staffCertService.listCertifications());
    }

    @PostMapping("/certifications")
    public ApiResponse<StaffCertification> addCertification(@RequestBody StaffCertification req) {
        return ApiResponse.ok(staffCertService.addCertification(req));
    }
}
