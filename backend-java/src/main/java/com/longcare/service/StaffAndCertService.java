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
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class StaffAndCertService {
    private final StaffRepository staffRepo;
    private final StaffCertificationRepository certRepo;
    private final WorkOrderRepository workOrderRepo;
    private final QualityEvaluationRepository evalRepo;
    private final FamilyReviewRepository reviewRepo;
    private final ComplaintRecordRepository complaintRepo;
    private final TrainingRecordRepository trainingRepo;
    private final StaffScoreHistoryRepository scoreHistoryRepo;
    private final StaffLevelRuleRepository levelRuleRepo;
    private final GmCryptoService gmCryptoService;
    private final AuditService auditService;

    public StaffAndCertService(StaffRepository staffRepo,
                               StaffCertificationRepository certRepo,
                               WorkOrderRepository workOrderRepo,
                               QualityEvaluationRepository evalRepo,
                               FamilyReviewRepository reviewRepo,
                               ComplaintRecordRepository complaintRepo,
                               TrainingRecordRepository trainingRepo,
                               StaffScoreHistoryRepository scoreHistoryRepo,
                               StaffLevelRuleRepository levelRuleRepo,
                               GmCryptoService gmCryptoService,
                               AuditService auditService) {
        this.staffRepo = staffRepo;
        this.certRepo = certRepo;
        this.workOrderRepo = workOrderRepo;
        this.evalRepo = evalRepo;
        this.reviewRepo = reviewRepo;
        this.complaintRepo = complaintRepo;
        this.trainingRepo = trainingRepo;
        this.scoreHistoryRepo = scoreHistoryRepo;
        this.levelRuleRepo = levelRuleRepo;
        this.gmCryptoService = gmCryptoService;
        this.auditService = auditService;
    }

    public List<Staff> listStaff() {
        return staffRepo.findByTenantId(TenantContext.get().tenantId());
    }

    public List<StaffScoreHistory> listScoreHistory(String staffId) {
        return scoreHistoryRepo.findByStaffIdOrderByCalculatedAtDesc(staffId);
    }

    public List<StaffScoreHistory> listAllScoreHistory() {
        String tid = TenantContext.get().tenantId();
        return scoreHistoryRepo.findAll().stream()
                .filter(h -> tid.equals(h.getTenantId()))
                .toList();
    }

    public List<StaffLevelRule> listLevelRules() {
        return levelRuleRepo.findByTenantId(TenantContext.get().tenantId());
    }

    public StaffLevelRule saveLevelRule(StaffLevelRule req) {
        if (req.getId() == null) req.setId("SLR-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        req.setTenantId(TenantContext.get().tenantId());
        return levelRuleRepo.save(req);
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
        if (req.getSiteId() == null) req.setSiteId(TenantContext.get().siteId());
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

    /**
     * 6 维评分权重、等级阈值与统计数据全部源自数据库实时配置与记录 (PRD 4.6 / FR-25)。
     */
    @Transactional
    public Staff recalculateFromDb(String staffId, QualityEvaluation latestEval) {
        Staff staff = staffRepo.findById(staffId)
                .orElseThrow(() -> new BusinessException("NOT_FOUND", "长护师不存在"));
        StaffLevelRule rule = levelRuleRepo.findFirstByTenantIdAndStatusOrderByIdAsc(staff.getTenantId(), "ACTIVE")
                .orElseThrow(() -> new BusinessException("STAFF_LEVEL_RULE_NOT_FOUND",
                        "未在数据库配置有效的长护师评分与等级规则（staff_level_rule）"));

        List<WorkOrder> staffOrders = workOrderRepo.findByTenantId(staff.getTenantId()).stream()
                .filter(w -> staffId.equals(w.getStaffId()))
                .toList();

        double dutyScore = staffOrders.stream()
                .filter(w -> w.getDutyScore() != null)
                .mapToDouble(w -> w.getDutyScore().doubleValue())
                .average()
                .orElse(0.0);

        List<QualityEvaluation> evals = evalRepo.findByTenantId(staff.getTenantId()).stream()
                .filter(e -> staffId.equals(e.getStaffId()))
                .toList();
        QualityEvaluation effectiveEval = latestEval != null ? latestEval
                : (evals.isEmpty() ? null : evals.get(evals.size() - 1));

        if (effectiveEval != null && !"NONE".equalsIgnoreCase(effectiveEval.getVetoHit())) {
            staff.setRatingScore(BigDecimal.ZERO);
            staff.setRatingLevel("D");
            staff.setDispatchStatus("PAUSED");
            saveScoreHistory(staff, dutyScore, 0, 0, 0, 0, 0, 0, "D", effectiveEval.getVetoHit());
            auditService.log(staff.getTenantId(), TenantContext.get().userId(),
                    "STAFF_RATING", "VETO_DOWNGRADE",
                    "Staff " + staff.getName() + " downgraded to D due to veto=" + effectiveEval.getVetoHit(), "SUCCESS");
            return staffRepo.save(staff);
        }

        double evalScore = evals.stream()
                .mapToDouble(e -> (e.getCatAScore().doubleValue() + e.getCatBScore().doubleValue() + e.getCatCScore().doubleValue()) / 3.0)
                .average()
                .orElse(0.0);

        double satisfactionScore = reviewRepo.findByStaffId(staffId).stream()
                .mapToDouble(r -> r.getScore().doubleValue())
                .average()
                .orElse(0.0);

        long complaintPenaltyCount = complaintRepo.findByTenantIdOrderByCreatedAtDesc(staff.getTenantId()).stream()
                .filter(c -> c.getContent() != null && c.getContent().contains(staff.getName()))
                .count();
        long exceptionPenaltyCount = staffOrders.stream()
                .filter(w -> "QC_RECTIFYING".equalsIgnoreCase(w.getStatus()) || "EXCEPTION_REVIEW".equalsIgnoreCase(w.getStatus()))
                .count();
        double complaintScore = Math.max(0.0, 100.0 - complaintPenaltyCount * 15.0 - exceptionPenaltyCount * 10.0);

        List<StaffCertification> certs = certRepo.findByStaffId(staffId);
        double certRatio = certs.isEmpty() ? 0.0
                : (double) certs.stream().filter(c -> !c.getExpireDate().isBefore(LocalDate.now())).count() / certs.size() * 100.0;
        long passedTraining = trainingRepo.findByTenantId(staff.getTenantId()).stream()
                .filter(t -> t.getParticipants() != null && t.getParticipants().contains(staff.getName()) && "PASSED".equalsIgnoreCase(t.getResult()))
                .count();
        double certTrainScore = Math.min(100.0, certRatio * 0.7 + (passedTraining > 0 ? 30.0 : 0.0));

        long completedOrders = staffOrders.stream()
                .filter(w -> List.of("PENDING_SETTLEMENT", "SETTLEMENT_LOCKED", "SETTLED").contains(w.getStatus()))
                .count();
        double volumeScore = staffOrders.isEmpty() ? 0.0 : (double) completedOrders / staffOrders.size() * 100.0;

        double composite = dutyScore * rule.getDutyWeight().doubleValue()
                + evalScore * rule.getEvalWeight().doubleValue()
                + satisfactionScore * rule.getSatisfactionWeight().doubleValue()
                + complaintScore * rule.getComplaintWeight().doubleValue()
                + certTrainScore * rule.getCertTrainWeight().doubleValue()
                + volumeScore * rule.getVolumeWeight().doubleValue();

        BigDecimal rounded = BigDecimal.valueOf(composite).setScale(2, RoundingMode.HALF_UP);
        staff.setRatingScore(rounded);
        String level;
        if (composite >= rule.getThresholdA().doubleValue()) level = "A";
        else if (composite >= rule.getThresholdB().doubleValue()) level = "B";
        else if (composite >= rule.getThresholdC().doubleValue()) level = "C";
        else {
            level = "D";
            staff.setDispatchStatus("PAUSED");
        }
        staff.setRatingLevel(level);
        saveScoreHistory(staff, dutyScore, evalScore, satisfactionScore, complaintScore, certTrainScore, volumeScore, composite, level, "NONE");
        return staffRepo.save(staff);
    }

    private void saveScoreHistory(Staff staff, double duty, double eval, double sat, double cmp,
                                  double certTrain, double vol, double composite, String level, String veto) {
        StaffScoreHistory h = new StaffScoreHistory();
        h.setId("SH-" + UUID.randomUUID().toString().substring(0, 8));
        h.setTenantId(staff.getTenantId());
        h.setStaffId(staff.getId());
        h.setDutyScore(BigDecimal.valueOf(duty).setScale(2, RoundingMode.HALF_UP));
        h.setEvalScore(BigDecimal.valueOf(eval).setScale(2, RoundingMode.HALF_UP));
        h.setSatisfactionScore(BigDecimal.valueOf(sat).setScale(2, RoundingMode.HALF_UP));
        h.setComplaintScore(BigDecimal.valueOf(cmp).setScale(2, RoundingMode.HALF_UP));
        h.setCertTrainScore(BigDecimal.valueOf(certTrain).setScale(2, RoundingMode.HALF_UP));
        h.setVolumeScore(BigDecimal.valueOf(vol).setScale(2, RoundingMode.HALF_UP));
        h.setCompositeScore(BigDecimal.valueOf(composite).setScale(2, RoundingMode.HALF_UP));
        h.setRatingLevel(level);
        h.setVetoHit(veto);
        scoreHistoryRepo.save(h);
    }
}
