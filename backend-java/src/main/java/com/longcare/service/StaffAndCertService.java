package com.longcare.service;

import com.longcare.common.BusinessException;
import com.longcare.common.GmCryptoService;
import com.longcare.common.TenantContext;
import com.longcare.domain.QualityEvaluation;
import com.longcare.domain.Staff;
import com.longcare.domain.StaffCertification;
import com.longcare.repository.StaffCertificationRepository;
import com.longcare.repository.StaffRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class StaffAndCertService {
    private final StaffRepository staffRepo;
    private final StaffCertificationRepository certRepo;
    private final GmCryptoService gmCryptoService;
    private final AuditService auditService;

    public StaffAndCertService(StaffRepository staffRepo,
                               StaffCertificationRepository certRepo,
                               GmCryptoService gmCryptoService,
                               AuditService auditService) {
        this.staffRepo = staffRepo;
        this.certRepo = certRepo;
        this.gmCryptoService = gmCryptoService;
        this.auditService = auditService;
    }

    public List<Staff> listStaff() {
        return staffRepo.findByTenantId(TenantContext.get().tenantId());
    }

    public Staff createStaff(Staff req, String secondaryRole) {
        if ("ASSESSOR".equalsIgnoreCase(req.getRoleType()) && "CAREGIVER".equalsIgnoreCase(secondaryRole)
                || "CAREGIVER".equalsIgnoreCase(req.getRoleType()) && "ASSESSOR".equalsIgnoreCase(secondaryRole)) {
            throw new BusinessException("ROLE_MUTEX_VIOLATION",
                    "合规拦截：评估员与长护师角色物理互斥，同人不可兼任评估与护理");
        }
        if (req.getId() == null) req.setId("ST-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        req.setTenantId(TenantContext.get().tenantId());
        if (req.getOrgId() == null) req.setOrgId(TenantContext.get().orgId());
        if (req.getSiteId() == null) req.setSiteId("SITE-01");
        if (req.getPhoneEncrypted() != null && req.getPhoneMasked() == null) {
            String raw = req.getPhoneEncrypted();
            req.setPhoneMasked(gmCryptoService.maskPhone(raw));
            req.setPhoneEncrypted(gmCryptoService.sm4Encrypt(raw));
        }
        return staffRepo.save(req);
    }

    public List<StaffCertification> listCertifications() {
        List<StaffCertification> certs = certRepo.findByTenantId(TenantContext.get().tenantId());
        LocalDate today = LocalDate.now();
        for (StaffCertification c : certs) {
            if (c.getExpireDate().isBefore(today)) {
                c.setStatus("EXPIRED");
            } else if (c.getExpireDate().isBefore(today.plusDays(30))) {
                c.setStatus("EXPIRING_SOON");
            } else {
                c.setStatus("VALID");
            }
        }
        return certs;
    }

    public StaffCertification addCertification(StaffCertification req) {
        Staff staff = staffRepo.findById(req.getStaffId())
                .orElseThrow(() -> new BusinessException("NOT_FOUND", "长护师不存在"));
        if ("ASSESSOR".equalsIgnoreCase(staff.getRoleType()) && !"ASSESSMENT".equalsIgnoreCase(req.getServiceType())) {
            throw new BusinessException("ROLE_MUTEX_VIOLATION", "评估员不可绑定护理服务资质");
        }
        if (req.getId() == null) req.setId("CE-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        req.setTenantId(TenantContext.get().tenantId());
        req.setStaffName(staff.getName());
        LocalDate today = LocalDate.now();
        if (req.getExpireDate().isBefore(today)) {
            req.setStatus("EXPIRED");
        } else if (req.getExpireDate().isBefore(today.plusDays(30))) {
            req.setStatus("EXPIRING_SOON");
        } else {
            req.setStatus("VALID");
        }
        return certRepo.save(req);
    }

    public void assertQualifiedForServices(String staffId, Set<String> requiredServiceTypes) {
        Staff staff = staffRepo.findById(staffId)
                .orElseThrow(() -> new BusinessException("STAFF_NOT_FOUND", "护理人员不存在"));
        if ("ASSESSOR".equalsIgnoreCase(staff.getRoleType())) {
            throw new BusinessException("ROLE_MUTEX_VIOLATION", "评估员与护理业务物理隔离，禁止派发护理工单");
        }
        if (!"ELIGIBLE".equalsIgnoreCase(staff.getDispatchStatus())) {
            throw new BusinessException("STAFF_DISPATCH_FROZEN", "该长护师当前派单状态为暂停：" + staff.getDispatchStatus());
        }
        List<StaffCertification> certs = certRepo.findByStaffId(staffId);
        LocalDate today = LocalDate.now();
        for (String reqType : requiredServiceTypes) {
            boolean hasValid = certs.stream().anyMatch(c ->
                    reqType.equalsIgnoreCase(c.getServiceType())
                            && !c.getExpireDate().isBefore(today)
                            && !"EXPIRED".equalsIgnoreCase(c.getStatus()));
            if (!hasValid) {
                throw new BusinessException("CERTIFICATION_MISSING_OR_EXPIRED",
                        "资质矩阵拦截：" + staff.getName() + " 缺少或已过期 [" + reqType + "] 有效执业资质");
            }
        }
    }

    public Staff applyEvaluationAndRecalculate(String staffId, QualityEvaluation eval, double satisfactionScore, double dutyScore) {
        Staff staff = staffRepo.findById(staffId)
                .orElseThrow(() -> new BusinessException("NOT_FOUND", "长护师不存在"));
        if (eval != null && !"NONE".equalsIgnoreCase(eval.getVetoHit())) {
            staff.setRatingScore(BigDecimal.valueOf(50.00));
            staff.setRatingLevel("D");
            staff.setDispatchStatus("PAUSED");
            auditService.log(staff.getTenantId(), TenantContext.get().userId(),
                    "STAFF_RATING", "VETO_DOWNGRADE",
                    "Staff " + staff.getName() + " downgraded to D due to veto=" + eval.getVetoHit(), "SUCCESS");
            return staffRepo.save(staff);
        }
        double evalAvg = eval == null ? 90.0
                : (eval.getCatAScore().doubleValue() + eval.getCatBScore().doubleValue() + eval.getCatCScore().doubleValue()) / 3.0;
        double certScore = certRepo.findByStaffId(staffId).stream().allMatch(c -> !c.getExpireDate().isBefore(LocalDate.now())) ? 95.0 : 50.0;
        double composite = dutyScore * 0.30 + evalAvg * 0.20 + satisfactionScore * 0.15 + 95.0 * 0.15 + certScore * 0.10 + 92.0 * 0.10;
        BigDecimal rounded = BigDecimal.valueOf(composite).setScale(2, RoundingMode.HALF_UP);
        staff.setRatingScore(rounded);
        if (composite >= 90) staff.setRatingLevel("A");
        else if (composite >= 80) staff.setRatingLevel("B");
        else if (composite >= 70) staff.setRatingLevel("C");
        else {
            staff.setRatingLevel("D");
            staff.setDispatchStatus("PAUSED");
        }
        return staffRepo.save(staff);
    }
}
