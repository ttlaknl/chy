package com.longcare.config;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.longcare.common.GmCryptoService;
import com.longcare.domain.*;
import com.longcare.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Component
public class DataSeeder implements CommandLineRunner {
    private final TenantOrgRepository tenantRepo;
    private final RolePermissionRepository roleRepo;
    private final StaffRepository staffRepo;
    private final StaffCertificationRepository certRepo;
    private final CatalogItemRepository catalogRepo;
    private final CityPolicyRepository policyRepo;
    private final ChannelRepository channelRepo;
    private final PromotionMaterialRepository promoRepo;
    private final ChannelVisitLogRepository visitRepo;
    private final LeadRecordRepository leadRepo;
    private final CareReceiverRepository customerRepo;
    private final AssessmentRepository assessmentRepo;
    private final CarePlanRepository planRepo;
    private final ContractRecordRepository contractRepo;
    private final WorkOrderRepository workOrderRepo;
    private final WorkOrderItemRepository workOrderItemRepo;
    private final EvidenceFileRepository evidenceRepo;
    private final QcRuleRepository qcRuleRepo;
    private final QualityEvaluationRepository evalRepo;
    private final QcAlertRepository alertRepo;
    private final MedicareSettlementRepository medicareRepo;
    private final MedicareSettlementItemRepository medicareItemRepo;
    private final CommercialSettlementRepository commercialRepo;
    private final CommercialSettlementItemRepository commercialItemRepo;
    private final ReconciliationDisputeRepository disputeRepo;
    private final CommissionRuleRepository commissionRepo;
    private final ClearingInstructionRepository clearingRepo;
    private final SelfPayItemRepository selfPayRepo;
    private final AccompanyOrderRepository accompanyRepo;
    private final BedsideHandoverRepository handoverRepo;
    private final ComplaintRecordRepository complaintRepo;
    private final TrainingRecordRepository trainingRepo;
    private final GovExportBatchRepository govRepo;
    private final EtlJobRepository etlRepo;
    private final ApiGatewayEndpointRepository gatewayRepo;
    private final AuditLogRepository auditRepo;
    private final PlatformConfigRepository configRepo;
    private final MessageTemplateRepository msgTemplateRepo;
    private final SysDictRepository dictRepo;
    private final SysUserAccountRepository accountRepo;
    private final FamilyReviewRepository reviewRepo;
    private final StaffScoreHistoryRepository scoreHistoryRepo;
    private final RegionalAdapterConfigRepository adapterRepo;
    private final CatalogMappingRepository mappingRepo;
    private final StaffLevelRuleRepository levelRuleRepo;
    private final CommissionBillRepository commissionBillRepo;
    private final FollowUpTaskRepository followUpRepo;
    private final ExceptionRecordRepository exceptionRepo;
    private final GmCryptoService gmCryptoService;
    private final ObjectMapper objectMapper;

    public DataSeeder(TenantOrgRepository tenantRepo, RolePermissionRepository roleRepo,
                      StaffRepository staffRepo, StaffCertificationRepository certRepo,
                      CatalogItemRepository catalogRepo, CityPolicyRepository policyRepo,
                      ChannelRepository channelRepo, PromotionMaterialRepository promoRepo,
                      ChannelVisitLogRepository visitRepo, LeadRecordRepository leadRepo,
                      CareReceiverRepository customerRepo, AssessmentRepository assessmentRepo,
                      CarePlanRepository planRepo, ContractRecordRepository contractRepo,
                      WorkOrderRepository workOrderRepo, WorkOrderItemRepository workOrderItemRepo,
                      EvidenceFileRepository evidenceRepo, QcRuleRepository qcRuleRepo,
                      QualityEvaluationRepository evalRepo, QcAlertRepository alertRepo,
                      MedicareSettlementRepository medicareRepo, MedicareSettlementItemRepository medicareItemRepo,
                      CommercialSettlementRepository commercialRepo, CommercialSettlementItemRepository commercialItemRepo,
                      ReconciliationDisputeRepository disputeRepo, CommissionRuleRepository commissionRepo,
                      ClearingInstructionRepository clearingRepo, SelfPayItemRepository selfPayRepo,
                      AccompanyOrderRepository accompanyRepo, BedsideHandoverRepository handoverRepo,
                      ComplaintRecordRepository complaintRepo, TrainingRecordRepository trainingRepo,
                      GovExportBatchRepository govRepo, EtlJobRepository etlRepo,
                      ApiGatewayEndpointRepository gatewayRepo, AuditLogRepository auditRepo,
                      PlatformConfigRepository configRepo, MessageTemplateRepository msgTemplateRepo,
                      SysDictRepository dictRepo, SysUserAccountRepository accountRepo,
                      FamilyReviewRepository reviewRepo, StaffScoreHistoryRepository scoreHistoryRepo,
                      RegionalAdapterConfigRepository adapterRepo, CatalogMappingRepository mappingRepo,
                      StaffLevelRuleRepository levelRuleRepo, CommissionBillRepository commissionBillRepo,
                      FollowUpTaskRepository followUpRepo, ExceptionRecordRepository exceptionRepo,
                      GmCryptoService gmCryptoService, ObjectMapper objectMapper) {
        this.tenantRepo = tenantRepo;
        this.roleRepo = roleRepo;
        this.staffRepo = staffRepo;
        this.certRepo = certRepo;
        this.catalogRepo = catalogRepo;
        this.policyRepo = policyRepo;
        this.channelRepo = channelRepo;
        this.promoRepo = promoRepo;
        this.visitRepo = visitRepo;
        this.leadRepo = leadRepo;
        this.customerRepo = customerRepo;
        this.assessmentRepo = assessmentRepo;
        this.planRepo = planRepo;
        this.contractRepo = contractRepo;
        this.workOrderRepo = workOrderRepo;
        this.workOrderItemRepo = workOrderItemRepo;
        this.evidenceRepo = evidenceRepo;
        this.qcRuleRepo = qcRuleRepo;
        this.evalRepo = evalRepo;
        this.alertRepo = alertRepo;
        this.medicareRepo = medicareRepo;
        this.medicareItemRepo = medicareItemRepo;
        this.commercialRepo = commercialRepo;
        this.commercialItemRepo = commercialItemRepo;
        this.disputeRepo = disputeRepo;
        this.commissionRepo = commissionRepo;
        this.clearingRepo = clearingRepo;
        this.selfPayRepo = selfPayRepo;
        this.accompanyRepo = accompanyRepo;
        this.handoverRepo = handoverRepo;
        this.complaintRepo = complaintRepo;
        this.trainingRepo = trainingRepo;
        this.govRepo = govRepo;
        this.etlRepo = etlRepo;
        this.gatewayRepo = gatewayRepo;
        this.auditRepo = auditRepo;
        this.configRepo = configRepo;
        this.msgTemplateRepo = msgTemplateRepo;
        this.dictRepo = dictRepo;
        this.accountRepo = accountRepo;
        this.reviewRepo = reviewRepo;
        this.scoreHistoryRepo = scoreHistoryRepo;
        this.adapterRepo = adapterRepo;
        this.mappingRepo = mappingRepo;
        this.levelRuleRepo = levelRuleRepo;
        this.commissionBillRepo = commissionBillRepo;
        this.followUpRepo = followUpRepo;
        this.exceptionRepo = exceptionRepo;
        this.gmCryptoService = gmCryptoService;
        this.objectMapper = objectMapper;
    }

    @Override
    public void run(String... args) throws Exception {
        if (catalogRepo.count() > 0) return;

        // 1. 国家36项标准服务目录
        try (InputStream is = new ClassPathResource("data/national_36_catalog.json").getInputStream()) {
            List<CatalogItem> items = objectMapper.readValue(is, new TypeReference<>() {});
            int i = 1;
            for (CatalogItem item : items) {
                item.setId(String.format("CAT-%03d", i++));
                item.setStatus("ACTIVE");
            }
            catalogRepo.saveAll(items);
        }

        // 2. 五级租户与组织架构
        TenantOrg hq = new TenantOrg();
        hq.setId("O001"); hq.setTenantId("T001"); hq.setOrgCode("WH-HY-001");
        hq.setName("武汉市汉阳长护服务中心"); hq.setOrgLevel("HQ"); hq.setOwnerName("李岚"); hq.setStaffCount(86);
        TenantOrg org2 = new TenantOrg();
        org2.setId("O002"); org2.setTenantId("T001"); org2.setParentId("O001"); org2.setOrgCode("WH-JC-014");
        org2.setName("晴川加盟站"); org2.setOrgLevel("FRANCHISEE"); org2.setOwnerName("周宁"); org2.setStaffCount(24);
        TenantOrg site1 = new TenantOrg();
        site1.setId("SITE-01"); site1.setTenantId("T001"); site1.setParentId("O002"); site1.setOrgCode("ST01");
        site1.setName("晴川一站点"); site1.setOrgLevel("SITE"); site1.setOwnerName("周宁"); site1.setStaffCount(15);
        TenantOrg site2 = new TenantOrg();
        site2.setId("SITE-02"); site2.setTenantId("T001"); site2.setParentId("O002"); site2.setOrgCode("ST02");
        site2.setName("五里站点"); site2.setOrgLevel("SITE"); site2.setOwnerName("王艳"); site2.setStaffCount(9);
        tenantRepo.saveAll(List.of(hq, org2, site1, site2));

        // 角色权限
        RolePermission r1 = new RolePermission();
        r1.setId("R001"); r1.setTenantId("T001"); r1.setRoleName("机构管理员"); r1.setDataScope("本租户"); r1.setPermissionsJson("[\"ALL\"]");
        RolePermission r2 = new RolePermission();
        r2.setId("R002"); r2.setTenantId("T001"); r2.setRoleName("质控专员"); r2.setDataScope("本租户-工单"); r2.setPermissionsJson("[\"QC_AUDIT\",\"ALERT_DISPATCH\"]");
        RolePermission r3 = new RolePermission();
        r3.setId("R003"); r3.setTenantId("T001"); r3.setRoleName("加盟商站长"); r3.setDataScope("本加盟商"); r3.setPermissionsJson("[\"SCHEDULE\",\"PROMO\",\"CLEARING_VIEW\"]");
        roleRepo.saveAll(List.of(r1, r2, r3));

        // 3. city_policy 一地一策
        CityPolicy p1 = new CityPolicy();
        p1.setId("P001"); p1.setTenantId("T001"); p1.setCityCode("420100"); p1.setCityName("武汉市（湖北样板）");
        p1.setArchiveRetentionYears(15); p1.setVideoRetentionDays(90); p1.setAttributionMode("FIRST_TOUCH");
        p1.setAttributionWindowDays(30); p1.setPolicyVersion("v2026.12");
        CityPolicy p2 = new CityPolicy();
        p2.setId("P002"); p2.setTenantId("T001"); p2.setCityCode("429005"); p2.setCityName("潜江市（湖北地市准入参照）");
        p2.setArchiveRetentionYears(15); p2.setVideoRetentionDays(90); p2.setPolicyVersion("v2026.11");
        policyRepo.saveAll(List.of(p1, p2));

        // 4. 长护师与评估员（物理互斥）
        Staff s1 = new Staff();
        s1.setId("ST001"); s1.setTenantId("T001"); s1.setOrgId("O002"); s1.setSiteId("SITE-01");
        s1.setName("周丽"); s1.setPhoneEncrypted(gmCryptoService.sm4Encrypt("13811112222")); s1.setPhoneMasked("138****2222");
        s1.setRoleType("CAREGIVER"); s1.setRatingScore(BigDecimal.valueOf(94)); s1.setRatingLevel("A");
        s1.setMonthlyOrders(32); s1.setMonthlyHours(BigDecimal.valueOf(64)); s1.setHomeLat(30.552); s1.setHomeLng(114.218);

        Staff s2 = new Staff();
        s2.setId("ST002"); s2.setTenantId("T001"); s2.setOrgId("O002"); s2.setSiteId("SITE-01");
        s2.setName("陈勇"); s2.setPhoneEncrypted(gmCryptoService.sm4Encrypt("13922223333")); s2.setPhoneMasked("139****3333");
        s2.setRoleType("CAREGIVER"); s2.setRatingScore(BigDecimal.valueOf(82)); s2.setRatingLevel("B");
        s2.setMonthlyOrders(28); s2.setMonthlyHours(BigDecimal.valueOf(58)); s2.setHomeLat(30.560); s2.setHomeLng(114.230);

        Staff s3 = new Staff();
        s3.setId("ST003"); s3.setTenantId("T001"); s3.setOrgId("O002"); s3.setSiteId("SITE-02");
        s3.setName("刘芳"); s3.setPhoneEncrypted(gmCryptoService.sm4Encrypt("13733334444")); s3.setPhoneMasked("137****4444");
        s3.setRoleType("CAREGIVER"); s3.setRatingScore(BigDecimal.valueOf(68)); s3.setRatingLevel("C");
        s3.setMonthlyOrders(21); s3.setMonthlyHours(BigDecimal.valueOf(42)); s3.setDispatchStatus("PAUSED");
        s3.setHomeLat(30.545); s3.setHomeLng(114.210);

        Staff s4 = new Staff();
        s4.setId("ST004"); s4.setTenantId("T001"); s4.setOrgId("O001"); s4.setSiteId("ALL");
        s4.setName("吴医生"); s4.setPhoneEncrypted(gmCryptoService.sm4Encrypt("13644445555")); s4.setPhoneMasked("136****5555");
        s4.setRoleType("ASSESSOR"); s4.setRatingScore(BigDecimal.valueOf(96)); s4.setRatingLevel("A");
        staffRepo.saveAll(List.of(s1, s2, s3, s4));

        StaffCertification c1 = new StaffCertification();
        c1.setId("CE001"); c1.setTenantId("T001"); c1.setStaffId("ST001"); c1.setStaffName("周丽");
        c1.setCertType("长期照护师证"); c1.setServiceType("LIFE_CARE"); c1.setCertNo("LTC-2026-001");
        c1.setExpireDate(LocalDate.of(2028, 6, 30)); c1.setStatus("VALID");
        StaffCertification c2 = new StaffCertification();
        c2.setId("CE002"); c2.setTenantId("T001"); c2.setStaffId("ST001"); c2.setStaffName("周丽");
        c2.setCertType("护士执业证"); c2.setServiceType("MEDICAL_CARE"); c2.setCertNo("MED-2026-009");
        c2.setExpireDate(LocalDate.of(2027, 8, 30)); c2.setStatus("VALID");
        StaffCertification c3 = new StaffCertification();
        c3.setId("CE003"); c3.setTenantId("T001"); c3.setStaffId("ST002"); c3.setStaffName("陈勇");
        c3.setCertType("健康证"); c3.setServiceType("LIFE_CARE"); c3.setCertNo("HLT-2025-088");
        c3.setExpireDate(LocalDate.now().plusDays(18)); c3.setStatus("EXPIRING_SOON");
        StaffCertification c4 = new StaffCertification();
        c4.setId("CE004"); c4.setTenantId("T001"); c4.setStaffId("ST003"); c4.setStaffName("刘芳");
        c4.setCertType("护理技能等级证"); c4.setServiceType("LIFE_CARE"); c4.setCertNo("SKL-2024-041");
        c4.setExpireDate(LocalDate.now().minusDays(15)); c4.setStatus("EXPIRED");
        certRepo.saveAll(List.of(c1, c2, c3, c4));

        // 5. 渠道、推广物料与线索
        Channel ch1 = new Channel();
        ch1.setId("CH001"); ch1.setTenantId("T001"); ch1.setName("晴川社区卫生服务中心"); ch1.setChannelType("机构渠道");
        ch1.setAttributionRule("FIRST_TOUCH"); ch1.setCommissionRate(BigDecimal.valueOf(0.12));
        Channel ch2 = new Channel();
        ch2.setId("CH002"); ch2.setTenantId("T001"); ch2.setName("家属推荐计划"); ch2.setChannelType("个人推广");
        ch2.setAttributionRule("FIRST_TOUCH"); ch2.setCommissionRate(BigDecimal.valueOf(0.05));
        channelRepo.saveAll(List.of(ch1, ch2));

        PromotionMaterial pm1 = new PromotionMaterial();
        pm1.setMaterialId("MAT-001"); pm1.setShortCode("QINGCHUAN01"); pm1.setTenantId("T001");
        pm1.setOrgId("O002"); pm1.setSiteId("SITE-01"); pm1.setChannelId("CH001");
        pm1.setPromoterId("ST001"); pm1.setPromoterName("周丽"); pm1.setPromoterRole("CAREGIVER");
        pm1.setMaterialType("H5_QR"); pm1.setLandingScene("长护险资格评估申请");
        pm1.setTargetUrl("/landing/QINGCHUAN01"); pm1.setCommissionEligible(true); pm1.setPvCount(128L); pm1.setUvCount(84L);

        PromotionMaterial pm2 = new PromotionMaterial();
        pm2.setMaterialId("MAT-002"); pm2.setShortCode("WULI02"); pm2.setTenantId("T001");
        pm2.setOrgId("O002"); pm2.setSiteId("SITE-02"); pm2.setChannelId("CH002");
        pm2.setPromoterId("ST002"); pm2.setPromoterName("陈勇"); pm2.setPromoterRole("SITE_STAFF");
        pm2.setMaterialType("MINIAPP_QR"); pm2.setLandingScene("院前陪诊预约");
        pm2.setTargetUrl("/landing/WULI02"); pm2.setCommissionEligible(true); pm2.setPvCount(76L); pm2.setUvCount(52L);
        promoRepo.saveAll(List.of(pm1, pm2));

        ChannelVisitLog vis1 = new ChannelVisitLog();
        vis1.setId("VIS-001"); vis1.setTenantId("T001"); vis1.setMaterialId("MAT-001"); vis1.setShortCode("QINGCHUAN01");
        vis1.setVisitorKey("WX-U1001"); vis1.setTouchType("QR_SCAN"); vis1.setIsNewVisitor(true); vis1.setConvertedLeadId("L001");
        visitRepo.save(vis1);

        LeadRecord l1 = new LeadRecord();
        l1.setId("L001"); l1.setTenantId("T001"); l1.setOrgId("O002"); l1.setSiteId("SITE-01");
        l1.setName("张桂芳"); l1.setPhoneEncrypted(gmCryptoService.sm4Encrypt("13800001111")); l1.setPhoneMasked("138****1111");
        l1.setSourceType("PROMO_QR"); l1.setSourceMaterialId("MAT-001"); l1.setTouchType("H5_QR");
        l1.setChannelId("CH001"); l1.setPromoterId("ST001"); l1.setCommissionEligible(true);
        l1.setAttributionExpireAt(Instant.now().plus(25, ChronoUnit.DAYS)); l1.setStage("CONTRACTED");

        LeadRecord l2 = new LeadRecord();
        l2.setId("L002"); l2.setTenantId("T001"); l2.setOrgId("O002"); l2.setSiteId("SITE-01");
        l2.setName("孙大爷"); l2.setPhoneEncrypted(gmCryptoService.sm4Encrypt("13900002222")); l2.setPhoneMasked("139****2222");
        l2.setSourceType("PROMO_QR"); l2.setSourceMaterialId("MAT-002"); l2.setTouchType("MINIAPP_QR");
        l2.setChannelId("CH002"); l2.setPromoterId("ST002"); l2.setCommissionEligible(true);
        l2.setAttributionExpireAt(Instant.now().plus(28, ChronoUnit.DAYS)); l2.setStage("ASSESSING");
        leadRepo.saveAll(List.of(l1, l2));

        // 6. 客户档案、评估、护理计划、合同
        CareReceiver cu1 = new CareReceiver();
        cu1.setId("CU001"); cu1.setTenantId("T001"); cu1.setOrgId("O002"); cu1.setSiteId("SITE-01");
        cu1.setArchiveNo("WH-C-0001"); cu1.setName("王秀兰");
        cu1.setIdNoEncrypted(gmCryptoService.sm4Encrypt("420105194503120028")); cu1.setIdNoMasked("4201**********0028");
        cu1.setPhoneEncrypted(gmCryptoService.sm4Encrypt("13800138001")); cu1.setPhoneMasked("138****8001");
        cu1.setDisabilityLevel("中度失能"); cu1.setFundingType("MEDICARE"); cu1.setAddress("武汉市汉阳区晴川街18号");
        cu1.setLat(30.553); cu1.setLng(114.219); cu1.setStatus("ACTIVE");

        CareReceiver cu2 = new CareReceiver();
        cu2.setId("CU002"); cu2.setTenantId("T001"); cu2.setOrgId("O002"); cu2.setSiteId("SITE-01");
        cu2.setArchiveNo("WH-C-0002"); cu2.setName("刘建国");
        cu2.setIdNoEncrypted(gmCryptoService.sm4Encrypt("420105194108200015")); cu2.setIdNoMasked("4201**********0015");
        cu2.setPhoneEncrypted(gmCryptoService.sm4Encrypt("13800138002")); cu2.setPhoneMasked("138****8002");
        cu2.setDisabilityLevel("重度失能"); cu2.setFundingType("MEDICARE"); cu2.setAddress("武汉市汉阳区墨水湖路66号");
        cu2.setLat(30.548); cu2.setLng(114.212); cu2.setStatus("HOSPITALIZED_PAUSED");

        CareReceiver cu3 = new CareReceiver();
        cu3.setId("CU003"); cu3.setTenantId("T001"); cu3.setOrgId("O002"); cu3.setSiteId("SITE-02");
        cu3.setArchiveNo("WH-C-0003"); cu3.setName("赵阿姨");
        cu3.setIdNoEncrypted(gmCryptoService.sm4Encrypt("420105195206110042")); cu3.setIdNoMasked("4201**********0042");
        cu3.setPhoneEncrypted(gmCryptoService.sm4Encrypt("13800138003")); cu3.setPhoneMasked("138****8003");
        cu3.setDisabilityLevel("轻度失能"); cu3.setFundingType("SELF_PAY"); cu3.setAddress("武汉市汉阳区五里新村9栋");
        cu3.setLat(30.542); cu3.setLng(114.205); cu3.setStatus("ACTIVE");
        customerRepo.saveAll(List.of(cu1, cu2, cu3));

        Assessment a1 = new Assessment();
        a1.setId("AS001"); a1.setTenantId("T001"); a1.setCustomerId("CU001"); a1.setCustomerName("王秀兰");
        a1.setAssessorId("ST004"); a1.setAssessorName("吴医生"); a1.setDisabilityLevel("中度失能");
        a1.setScaleSummary("Barthel 评分 45 分，需要进食、翻身与生命体征照护");
        a1.setServiceAdvice("建议居家护理，每周4次"); a1.setStatus("DELIVERED"); a1.setDeliveredAt(Instant.now().minus(5, ChronoUnit.DAYS));

        Assessment a2 = new Assessment();
        a2.setId("AS002"); a2.setTenantId("T001"); a2.setCustomerId("CU002"); a2.setCustomerName("刘建国");
        a2.setAssessorId("ST004"); a2.setAssessorName("吴医生"); a2.setDisabilityLevel("重度失能");
        a2.setScaleSummary("Barthel 评分 20 分，伴压力性损伤风险");
        a2.setServiceAdvice("建议专护+压疮监测"); a2.setStatus("PENDING_REVIEW");
        assessmentRepo.saveAll(List.of(a1, a2));

        CarePlan cp1 = new CarePlan();
        cp1.setId("PL001"); cp1.setTenantId("T001"); cp1.setOrgId("O002"); cp1.setSiteId("SITE-01");
        cp1.setCustomerId("CU001"); cp1.setCustomerName("王秀兰"); cp1.setAssessmentId("AS001");
        cp1.setItemsJson("[\"01.02.008\",\"01.04.012\"]"); cp1.setWeeklyFrequency(4);
        cp1.setSignStatus("THREE_PARTY_SIGNED"); cp1.setStatus("ACTIVE");

        CarePlan cp2 = new CarePlan();
        cp2.setId("PL002"); cp2.setTenantId("T001"); cp2.setOrgId("O002"); cp2.setSiteId("SITE-01");
        cp2.setCustomerId("CU002"); cp2.setCustomerName("刘建国"); cp2.setAssessmentId("AS002");
        cp2.setItemsJson("[\"02.01.021\"]"); cp2.setWeeklyFrequency(5);
        cp2.setClinicalIndication("高血压伴脑卒中后遗症"); cp2.setDoctorOrderRef("RX-20261130-88");
        cp2.setSignStatus("PENDING_FAMILY"); cp2.setStatus("DRAFT");
        planRepo.saveAll(List.of(cp1, cp2));

        ContractRecord ct1 = new ContractRecord();
        ct1.setId("CT001"); ct1.setTenantId("T001"); ct1.setCustomerId("CU001"); ct1.setCustomerName("王秀兰");
        ct1.setContractType("长护险服务协议"); ct1.setSignTrack("DUAL_TRACK");
        ct1.setSm3Digest(gmCryptoService.sm3Hex("CT001:CU001")); ct1.setPaperQrCode("QR-CT001"); ct1.setStatus("ACTIVE");
        contractRepo.save(ct1);

        // 7. 工单与冻结快照
        WorkOrder wo1 = new WorkOrder();
        wo1.setId("W001"); wo1.setTenantId("T001"); wo1.setOrgId("O002"); wo1.setSiteId("SITE-01");
        wo1.setOrderNo("WO-20261201-001"); wo1.setPlanId("PL001"); wo1.setCustomerId("CU001"); wo1.setCustomerName("王秀兰");
        wo1.setStaffId("ST001"); wo1.setStaffName("周丽"); wo1.setFundingType("MEDICARE");
        wo1.setCheckInTime(Instant.now().minus(90, ChronoUnit.MINUTES));
        wo1.setCheckOutTime(Instant.now().minus(40, ChronoUnit.MINUTES));
        wo1.setDurationMinutes(50); wo1.setGeofencePassed(true);
        wo1.setWatermarkPhotoHash(gmCryptoService.sm3Hex("W001:WATERMARK"));
        wo1.setSopCompletedJson("[\"确认食物温度\",\"抬高床头35度\",\"定时翻身拍背\"]");
        wo1.setVitalsJson("{\"bp\":\"124/76\",\"hr\":72}");
        wo1.setSignTrack("PAPER_QR"); wo1.setSignerId("FAM-WANG"); wo1.setPaperQrCode("QR-W001-WO-20261201-001");
        wo1.setDutyScore(BigDecimal.valueOf(96)); wo1.setStatus("PENDING_SETTLEMENT");
        wo1.setCreatedAt(Instant.now().minus(2, ChronoUnit.DAYS));

        WorkOrder wo2 = new WorkOrder();
        wo2.setId("W002"); wo2.setTenantId("T001"); wo2.setOrgId("O002"); wo2.setSiteId("SITE-01");
        wo2.setOrderNo("WO-20261201-002"); wo2.setPlanId("PL001"); wo2.setCustomerId("CU001"); wo2.setCustomerName("王秀兰");
        wo2.setStaffId("ST001"); wo2.setStaffName("周丽"); wo2.setFundingType("MEDICARE");
        wo2.setPaperQrCode("QR-W002-WO-20261201-002");
        wo2.setStatus("ACCEPTED");
        wo2.setCreatedAt(Instant.now());

        WorkOrder wo3 = new WorkOrder();
        wo3.setId("W003"); wo3.setTenantId("T001"); wo3.setOrgId("O002"); wo3.setSiteId("SITE-02");
        wo3.setOrderNo("WO-20261201-003"); wo3.setCustomerId("CU003"); wo3.setCustomerName("赵阿姨");
        wo3.setStaffId("ST002"); wo3.setStaffName("陈勇"); wo3.setFundingType("SELF_PAY");
        wo3.setPaperQrCode("QR-W003-WO-20261201-003");
        wo3.setDurationMinutes(40); wo3.setGeofencePassed(true);
        wo3.setCheckInTime(Instant.now().minus(120, ChronoUnit.MINUTES));
        wo3.setCheckOutTime(Instant.now().minus(80, ChronoUnit.MINUTES));
        wo3.setWatermarkPhotoHash(gmCryptoService.sm3Hex("W003:WATERMARK"));
        wo3.setSopCompletedJson("[\"关节屈伸训练\"]"); wo3.setVitalsJson("{\"bp\":\"120/75\"}");
        wo3.setSignTrack("ELECTRONIC"); wo3.setSignerId("CU003");
        wo3.setDutyScore(BigDecimal.valueOf(92)); wo3.setStatus("PENDING_SETTLEMENT");
        wo3.setCreatedAt(Instant.now().minus(1, ChronoUnit.DAYS));
        workOrderRepo.saveAll(List.of(wo1, wo2, wo3));

        WorkOrderItem woi1 = new WorkOrderItem();
        woi1.setId("WOI-001"); woi1.setTenantId("T001"); woi1.setWorkOrderId("W001");
        woi1.setItemCode("01.02.008"); woi1.setItemName("协助进食/进水");
        woi1.setSopSnapshotJson("[\"确认食物温度与性状\",\"抬高床头30-45度\",\"小口慢喂防呛咳并记录进食量\"]");
        woi1.setUnitPrice(BigDecimal.valueOf(45.00)); woi1.setPolicyVersion("v2026.12");
        WorkOrderItem woi2 = new WorkOrderItem();
        woi2.setId("WOI-002"); woi2.setTenantId("T001"); woi2.setWorkOrderId("W001");
        woi2.setItemCode("01.04.012"); woi2.setItemName("定时翻身拍背叩击");
        woi2.setSopSnapshotJson("[\"检查骨隆突受压部位\",\"30度侧卧减压垫放置\",\"由下而上由外向内拍背\"]");
        woi2.setUnitPrice(BigDecimal.valueOf(45.00)); woi2.setPolicyVersion("v2026.12");
        WorkOrderItem woi3 = new WorkOrderItem();
        woi3.setId("WOI-003"); woi3.setTenantId("T001"); woi3.setWorkOrderId("W002");
        woi3.setItemCode("01.02.008"); woi3.setItemName("协助进食/进水");
        woi3.setSopSnapshotJson("[\"确认食物温度与性状\",\"抬高床头30-45度\",\"小口慢喂防呛咳并记录进食量\"]");
        woi3.setUnitPrice(BigDecimal.valueOf(45.00)); woi3.setPolicyVersion("v2026.12");
        WorkOrderItem woi4 = new WorkOrderItem();
        woi4.setId("WOI-004"); woi4.setTenantId("T001"); woi4.setWorkOrderId("W003");
        woi4.setItemCode("01.05.015"); woi4.setItemName("肢体被动活动训练");
        woi4.setSopSnapshotJson("[\"确认无骨折脱位禁忌\",\"按大关节到小关节轻柔活动\",\"观察表情耐受度并记录\"]");
        woi4.setUnitPrice(BigDecimal.valueOf(55.00)); woi4.setPolicyVersion("v2026.12");
        workOrderItemRepo.saveAll(List.of(woi1, woi2, woi3, woi4));

        EvidenceFile ev1 = new EvidenceFile();
        ev1.setId("EV-001"); ev1.setTenantId("T001"); ev1.setWorkOrderId("W001");
        ev1.setEvidenceType("CHECKIN_PHOTO"); ev1.setLat(30.553); ev1.setLng(114.219);
        ev1.setServerTimestamp(System.currentTimeMillis()); ev1.setMonotonicClockMs(120000L);
        ev1.setSm3Hash(wo1.getWatermarkPhotoHash());
        evidenceRepo.save(ev1);

        // 8. 质控规则与预警
        QcRule qr1 = new QcRule();
        qr1.setId("Q001"); qr1.setTenantId("T001"); qr1.setName("目录项目与服务时长匹配");
        qr1.setStage("事前+事后"); qr1.setSeverity("BLOCK"); qr1.setExpressionText("durationMinutes >= item.minDurationMinutes"); qr1.setHitCount(12);
        QcRule qr2 = new QcRule();
        qr2.setId("Q002"); qr2.setTenantId("T001"); qr2.setName("医疗护理类医嘱校验");
        qr2.setStage("事前"); qr2.setSeverity("BLOCK"); qr2.setExpressionText("requiresDoctorOrder => doctorOrderRef != null"); qr2.setHitCount(3);
        qcRuleRepo.saveAll(List.of(qr1, qr2));

        QualityEvaluation qe1 = new QualityEvaluation();
        qe1.setId("QA001"); qe1.setTenantId("T001"); qe1.setWorkOrderId("W001"); qe1.setStaffId("ST001");
        qe1.setCustomerName("王秀兰"); qe1.setCatAScore(BigDecimal.valueOf(94)); qe1.setCatBScore(BigDecimal.valueOf(90));
        qe1.setCatCScore(BigDecimal.valueOf(92)); qe1.setVetoHit("NONE"); qe1.setResult("PASSED");
        evalRepo.save(qe1);

        QcAlert al1 = new QcAlert();
        al1.setId("AL001"); al1.setTenantId("T001"); al1.setAlertType("证照即将到期");
        al1.setTargetRef("陈勇 - 健康证 (18天后到期)"); al1.setSource("证照效期监控"); al1.setStatus("OPEN");
        QcAlert al2 = new QcAlert();
        al2.setId("AL002"); al2.setTenantId("T001"); al2.setAlertType("住院状态熔断");
        al2.setTargetRef("刘建国 (WH-C-0002)"); al2.setSource("IF-10 住院接口"); al2.setStatus("OPEN");
        alertRepo.saveAll(List.of(al1, al2));

        // 9. 物理双账套、差异、分润、清分过渡台账
        MedicareSettlement ms1 = new MedicareSettlement();
        ms1.setId("MS001"); ms1.setTenantId("T001"); ms1.setBatchNo("SB-202611-01");
        ms1.setBillingMonth("2026-11"); ms1.setTotalAmount(BigDecimal.valueOf(286420.00));
        ms1.setPolicyVersion("v2026.12"); ms1.setStatus("CONFIRMED");
        medicareRepo.save(ms1);

        CommercialSettlement cs1 = new CommercialSettlement();
        cs1.setId("CS001"); cs1.setTenantId("T001"); cs1.setBatchNo("CB-202611-01");
        cs1.setBillingMonth("2026-11"); cs1.setTotalAmount(BigDecimal.valueOf(34200.00));
        cs1.setDistributableMargin(BigDecimal.valueOf(11970.00)); cs1.setStatus("CONFIRMED");
        commercialRepo.save(cs1);

        ReconciliationDispute di1 = new ReconciliationDispute();
        di1.setId("DI001"); di1.setTenantId("T001"); di1.setCode("DF-1201-01");
        di1.setDisputeType("金额差异"); di1.setAmount(BigDecimal.valueOf(320.00)); di1.setOwnerName("财务-刘");
        di1.setReason("日终对账工时折算四舍五入差异"); di1.setStatus("OPEN");
        disputeRepo.save(di1);

        CommissionRule cm1 = new CommissionRule();
        cm1.setId("CM001"); cm1.setTenantId("T001"); cm1.setName("机构渠道非基金分润");
        cm1.setBaseType("NON_FUND_MARGIN"); cm1.setRate(BigDecimal.valueOf(0.12));
        CommissionRule cm2 = new CommissionRule();
        cm2.setId("CM002"); cm2.setTenantId("T001"); cm2.setName("自费服务推荐奖励");
        cm2.setBaseType("SELF_PAY_MARGIN"); cm2.setRate(BigDecimal.valueOf(0.05));
        commissionRepo.saveAll(List.of(cm1, cm2));

        ClearingInstruction cl1 = new ClearingInstruction();
        cl1.setId("CL001"); cl1.setTenantId("T001"); cl1.setInstructionNo("CI-20261201-01");
        cl1.setPayeeName("晴川加盟站"); cl1.setAmount(BigDecimal.valueOf(12600.00)); cl1.setStatus("GENERATED");
        ClearingInstruction cl2 = new ClearingInstruction();
        cl2.setId("CL002"); cl2.setTenantId("T001"); cl2.setInstructionNo("CI-20261130-08");
        cl2.setPayeeName("周丽"); cl2.setAmount(BigDecimal.valueOf(4800.00));
        cl2.setBankReceiptNo("CMB-20261130-99128"); cl2.setOperatorId("finance_op1"); cl2.setStatus("OFFLINE_EXECUTED");
        clearingRepo.saveAll(List.of(cl1, cl2));

        // 10. 自费分级目录
        SelfPayItem sp1 = new SelfPayItem();
        sp1.setId("SP001"); sp1.setTenantId("T001"); sp1.setItemCode("HQ-001"); sp1.setScope("HQ");
        sp1.setSiteCode("HQ"); sp1.setSiteName("总部统一"); sp1.setName("专项康复训练");
        sp1.setPrice(BigDecimal.valueOf(180)); sp1.setMinPrice(BigDecimal.valueOf(150)); sp1.setMaxPrice(BigDecimal.valueOf(260));
        sp1.setCategory("增值服务"); sp1.setPublicityChannel("BOTH");
        SelfPayItem sp2 = new SelfPayItem();
        sp2.setId("SP002"); sp2.setTenantId("T001"); sp2.setItemCode("SITE-ST01-001"); sp2.setScope("SITE");
        sp2.setSiteCode("ST01"); sp2.setSiteName("晴川一站点"); sp2.setName("上门助浴尊享服务");
        sp2.setPrice(BigDecimal.valueOf(120)); sp2.setMinPrice(BigDecimal.valueOf(90)); sp2.setMaxPrice(BigDecimal.valueOf(200));
        sp2.setCategory("生活增值"); sp2.setPublicityChannel("BOTH");
        selfPayRepo.saveAll(List.of(sp1, sp2));

        // 11. 院前陪诊与院中陪护交接
        AccompanyOrder ao1 = new AccompanyOrder();
        ao1.setId("AC001"); ao1.setTenantId("T001"); ao1.setOrgId("O002"); ao1.setSiteId("SITE-01");
        ao1.setOrderNo("AC-1202-01"); ao1.setCustomerId("CU001"); ao1.setCustomerName("王秀兰");
        ao1.setOrderType("PRE_ACCOMPANY"); ao1.setBillingMode("PER_VISIT"); ao1.setFundingType("COMMERCIAL");
        ao1.setHospitalWard("同济医院 / 老年科门诊"); ao1.setDaysOrVisits(1); ao1.setAmount(BigDecimal.valueOf(260));
        ao1.setActiveStaffId("ST001"); ao1.setStatus("PENDING");

        AccompanyOrder ao2 = new AccompanyOrder();
        ao2.setId("IP001"); ao2.setTenantId("T001"); ao2.setOrgId("O002"); ao2.setSiteId("SITE-01");
        ao2.setOrderNo("IP-1201-01"); ao2.setCustomerId("CU002"); ao2.setCustomerName("刘建国");
        ao2.setOrderType("INPATIENT_BEDSIDE"); ao2.setBillingMode("PER_DAY_SHIFT"); ao2.setFundingType("COMMERCIAL");
        ao2.setHospitalWard("协和医院 / 骨科 3 病区"); ao2.setDaysOrVisits(3); ao2.setAmount(BigDecimal.valueOf(960));
        ao2.setExpectedDischargeDate(LocalDate.now().plusDays(3)); ao2.setActiveStaffId("ST002"); ao2.setStatus("IN_PROGRESS");
        accompanyRepo.saveAll(List.of(ao1, ao2));

        BedsideHandover ho1 = new BedsideHandover();
        ho1.setId("HO001"); ho1.setTenantId("T001"); ho1.setAccompanyOrderId("IP001");
        ho1.setFromStaffId("ST001"); ho1.setFromStaffName("周丽"); ho1.setToStaffId("ST002"); ho1.setToStaffName("陈勇");
        ho1.setVitalsNote("体温36.6℃，血压128/78mmHg"); ho1.setRiskNote("防压疮2小时翻身一次");
        ho1.setBelongingsNote("医保卡、水杯、轮椅完好");
        ho1.setFromConfirmed(true); ho1.setToConfirmed(true); ho1.setStatus("CONFIRMED"); ho1.setConfirmedAt(Instant.now());
        handoverRepo.save(ho1);

        // 12. 投诉、培训、G端输出、ETL、网关、配置
        ComplaintRecord cmp1 = new ComplaintRecord();
        cmp1.setId("CP001"); cmp1.setTenantId("T001"); cmp1.setCode("CMP-1201-01");
        cmp1.setCustomerName("王秀兰家属"); cmp1.setContent("希望提前确认下周排班时间");
        cmp1.setSlaDeadlineAt(Instant.now().plus(40, ChronoUnit.HOURS)); cmp1.setStatus("OPEN");
        complaintRepo.save(cmp1);

        TrainingRecord tr1 = new TrainingRecord();
        tr1.setId("TR001"); tr1.setTenantId("T001"); tr1.setCourseName("国家36项目录与弱网防篡改规范");
        tr1.setParticipants("周丽,陈勇"); tr1.setTrainingDate(LocalDate.now()); tr1.setResult("PASSED"); tr1.setStatus("COMPLETED");
        trainingRepo.save(tr1);

        GovExportBatch gd1 = new GovExportBatch();
        gd1.setId("GD001"); gd1.setTenantId("T001"); gd1.setBatchNo("GOV-20261201-01");
        gd1.setReceiver("湖北省医保监管平台(单向)");
        gd1.setAuthorizedFieldsJson("[\"orderNo\",\"fundingType\",\"status\",\"durationMinutes\",\"maskedCustomer\"]");
        gd1.setPayloadSnapshotJson("[{\"orderNo\":\"WO-20261201-001\",\"fundingType\":\"MEDICARE\",\"status\":\"PENDING_SETTLEMENT\",\"durationMinutes\":50,\"maskedCustomer\":\"王**\"}]");
        gd1.setRecordCount(1); gd1.setStatus("EXPORTED");
        govRepo.save(gd1);

        EtlJob et1 = new EtlJob();
        et1.setId("ET001"); et1.setTenantId("T001"); et1.setName("工单五层证据归集");
        et1.setSourceName("OLTP PostgreSQL"); et1.setTargetName("ClickHouse 监管集市"); et1.setCronExpr("0 0 2 * * ?"); et1.setStatus("SUCCESS");
        EtlJob et2 = new EtlJob();
        et2.setId("ET002"); et2.setTenantId("T001"); et2.setName("IF-08 政府字段级脱敏分发");
        et2.setSourceName("监管集市"); et2.setTargetName("G端单向输出"); et2.setCronExpr("0 10 3 * * ?"); et2.setStatus("SUCCESS");
        etlRepo.saveAll(List.of(et1, et2));

        ApiGatewayEndpoint gw1 = new ApiGatewayEndpoint();
        gw1.setId("IF-01"); gw1.setInterfaceCode("IF-01"); gw1.setName("医保长护险子系统接口");
        gw1.setProtocol("RESTful / 国密前置机"); gw1.setAdapterType("wuhan / qianjiang"); gw1.setTodayCalls(4286L); gw1.setSuccessRate("99.8%");
        ApiGatewayEndpoint gw2 = new ApiGatewayEndpoint();
        gw2.setId("IF-08"); gw2.setInterfaceCode("IF-08"); gw2.setName("G端监管数据单向输出接口");
        gw2.setProtocol("RESTful + ETL脱敏"); gw2.setAdapterType("UNIDIRECTIONAL_ONLY"); gw2.setTodayCalls(128L); gw2.setSuccessRate("100%");
        ApiGatewayEndpoint gw3 = new ApiGatewayEndpoint();
        gw3.setId("IF-12"); gw3.setInterfaceCode("IF-12"); gw3.setName("第三方灵活用工税务代征接口（预留）");
        gw3.setProtocol("HTTPS / 过渡期线下台账"); gw3.setAdapterType("RESERVED_P1"); gw3.setTodayCalls(0L); gw3.setSuccessRate("—"); gw3.setStatus("RESERVED");
        ApiGatewayEndpoint gw4 = new ApiGatewayEndpoint();
        gw4.setId("IF-13"); gw4.setInterfaceCode("IF-13"); gw4.setName("银行智能分账系统接口（预留）");
        gw4.setProtocol("CBS / 过渡期线下台账"); gw4.setAdapterType("RESERVED_P1"); gw4.setTodayCalls(0L); gw4.setSuccessRate("—"); gw4.setStatus("RESERVED");
        gatewayRepo.saveAll(List.of(gw1, gw2, gw3, gw4));

        PlatformConfig cf1 = new PlatformConfig();
        cf1.setId("CF001"); cf1.setParamKey("video_retention_days"); cf1.setParamName("视频监控留存天数"); cf1.setParamValue("90"); cf1.setScope("全平台");
        PlatformConfig cf2 = new PlatformConfig();
        cf2.setId("CF002"); cf2.setParamKey("evidence_cold_years"); cf2.setParamName("履约证据冷归档年限"); cf2.setParamValue("15"); cf2.setScope("湖北统筹区");
        PlatformConfig cf3 = new PlatformConfig();
        cf3.setId("CF003"); cf3.setParamKey("weaknet_sm3_chain"); cf3.setParamName("弱网单调时钟与SM3哈希链"); cf3.setParamValue("ENABLED"); cf3.setScope("移动端");
        configRepo.saveAll(List.of(cf1, cf2, cf3));

        MessageTemplate mt1 = new MessageTemplate();
        mt1.setId("MS001"); mt1.setName("服务开始提醒"); mt1.setChannel("微信小程序"); mt1.setScene("排班前2小时"); mt1.setContent("您预约的长护服务将于2小时后开始");
        MessageTemplate mt2 = new MessageTemplate();
        mt2.setId("MS002"); mt2.setName("家属双轨签字提醒"); mt2.setChannel("短信+微信"); mt2.setScene("签退待确认"); mt2.setContent("本次照护已完成，请通过电子签名或纸质回执确认");
        msgTemplateRepo.saveAll(List.of(mt1, mt2));

        SysDict d1 = new SysDict();
        d1.setId("DI001"); d1.setDictType("funding_type"); d1.setCode("MEDICARE"); d1.setLabel("长护险基金"); d1.setSortOrder(1);
        SysDict d2 = new SysDict();
        d2.setId("DI002"); d2.setDictType("funding_type"); d2.setCode("COMMERCIAL"); d2.setLabel("商业自费/陪护"); d2.setSortOrder(2);
        SysDict d3 = new SysDict();
        d3.setId("DI003"); d3.setDictType("channel_type"); d3.setCode("OFFLINE_TRANSITION"); d3.setLabel("线下过渡清分"); d3.setSortOrder(3);
        dictRepo.saveAll(List.of(d1, d2, d3));

        AuditLog alInit = new AuditLog();
        alInit.setId("AU001"); alInit.setTenantId("T001"); alInit.setOperatorId("system");
        alInit.setModule("SYSTEM"); alInit.setAction("INIT_SEED"); alInit.setDetail("初始化国家36项目录及示范租户基线数据"); alInit.setResult("SUCCESS");
        auditRepo.save(alInit);

        // 13. 系统账号、家属评价、评分历史与地方医保适配器配置（全量落库）
        SysUserAccount acc1 = new SysUserAccount();
        acc1.setId("ACC-01"); acc1.setTenantId("T001"); acc1.setOrgId("O001"); acc1.setSiteId("ALL");
        acc1.setUserId("admin"); acc1.setRole("HQ_ADMIN"); acc1.setTabLabel("机构后台");
        acc1.setDisplayName("总部管理员"); acc1.setShortLabel("总"); acc1.setDefaultRoute("/"); acc1.setSortOrder(1);

        SysUserAccount acc2 = new SysUserAccount();
        acc2.setId("ACC-02"); acc2.setTenantId("T001"); acc2.setOrgId("O002"); acc2.setSiteId("SITE-01");
        acc2.setUserId("site1_mgr"); acc2.setRole("SITE_MANAGER"); acc2.setTabLabel("加盟商/站点");
        acc2.setDisplayName("晴川站长"); acc2.setShortLabel("站"); acc2.setDefaultRoute("/dual-ledger"); acc2.setSortOrder(2);

        SysUserAccount acc3 = new SysUserAccount();
        acc3.setId("ACC-03"); acc3.setTenantId("T001"); acc3.setOrgId("O002"); acc3.setSiteId("SITE-01");
        acc3.setUserId("ST001"); acc3.setRole("CAREGIVER"); acc3.setTabLabel("长护师");
        acc3.setDisplayName("周丽(A级)"); acc3.setShortLabel("护"); acc3.setDefaultRoute("/mobile");
        acc3.setLinkedStaffId("ST001"); acc3.setSortOrder(3);

        SysUserAccount acc4 = new SysUserAccount();
        acc4.setId("ACC-04"); acc4.setTenantId("T001"); acc4.setOrgId("O002"); acc4.setSiteId("SITE-01");
        acc4.setUserId("FAM-WANG"); acc4.setRole("FAMILY"); acc4.setTabLabel("家属");
        acc4.setDisplayName("王秀兰家属"); acc4.setShortLabel("属"); acc4.setDefaultRoute("/mobile");
        acc4.setLinkedCustomerId("CU001"); acc4.setSortOrder(4);

        SysUserAccount acc5 = new SysUserAccount();
        acc5.setId("ACC-05"); acc5.setTenantId("T001"); acc5.setOrgId("O001"); acc5.setSiteId("ALL");
        acc5.setUserId("qc_auditor"); acc5.setRole("QC_AUDITOR"); acc5.setTabLabel("质控/G端输出");
        acc5.setDisplayName("内部质控专员"); acc5.setShortLabel("控"); acc5.setDefaultRoute("/qc"); acc5.setSortOrder(5);
        accountRepo.saveAll(List.of(acc1, acc2, acc3, acc4, acc5));

        FamilyReview rv1 = new FamilyReview();
        rv1.setId("REV-001"); rv1.setTenantId("T001"); rv1.setWorkOrderId("W001");
        rv1.setStaffId("ST001"); rv1.setCustomerId("CU001"); rv1.setScore(BigDecimal.valueOf(96));
        rv1.setComment("服务细致耐心，按时到岗");
        FamilyReview rv2 = new FamilyReview();
        rv2.setId("REV-002"); rv2.setTenantId("T001"); rv2.setWorkOrderId("W003");
        rv2.setStaffId("ST002"); rv2.setCustomerId("CU003"); rv2.setScore(BigDecimal.valueOf(90));
        rv2.setComment("操作规范，主动沟通康复细节");
        reviewRepo.saveAll(List.of(rv1, rv2));

        StaffScoreHistory sh1 = new StaffScoreHistory();
        sh1.setId("SH-001"); sh1.setTenantId("T001"); sh1.setStaffId("ST001");
        sh1.setDutyScore(BigDecimal.valueOf(96)); sh1.setEvalScore(BigDecimal.valueOf(92));
        sh1.setSatisfactionScore(BigDecimal.valueOf(96)); sh1.setComplaintScore(BigDecimal.valueOf(100));
        sh1.setCertTrainScore(BigDecimal.valueOf(100)); sh1.setVolumeScore(BigDecimal.valueOf(100));
        sh1.setCompositeScore(BigDecimal.valueOf(96.60)); sh1.setRatingLevel("A"); sh1.setVetoHit("NONE");
        scoreHistoryRepo.save(sh1);

        RegionalAdapterConfig ad1 = new RegionalAdapterConfig();
        ad1.setId("AD-WH"); ad1.setAdapterKey("wuhan"); ad1.setCityCode("420100");
        ad1.setCityName("武汉市（样板统筹区）"); ad1.setProtocol("RESTful + 国密SM4前置机");
        ad1.setEndpointUrl("/api/gateway/adapter/wuhan");
        RegionalAdapterConfig ad2 = new RegionalAdapterConfig();
        ad2.setId("AD-QJ"); ad2.setAdapterKey("qianjiang"); ad2.setCityCode("429005");
        ad2.setCityName("潜江市（地市准入参照）"); ad2.setProtocol("WebService SOAP 适配");
        ad2.setEndpointUrl("/api/gateway/adapter/qianjiang");
        adapterRepo.saveAll(List.of(ad1, ad2));

        // 14. P0-2 扩展数据：评分等级规则、地方目录映射、分润账单、复评续约任务、现场异常上报
        StaffLevelRule slr = new StaffLevelRule();
        slr.setId("SLR-001"); slr.setTenantId("T001"); slr.setCityCode("420100");
        slr.setRuleName("武汉默认6维评分与等级规则");
        levelRuleRepo.save(slr);

        CatalogMapping map1 = new CatalogMapping();
        map1.setId("MAP-001"); map1.setTenantId("T001"); map1.setCityCode("420100"); map1.setCityName("武汉市");
        map1.setLegacyCode("WH-OLD-101"); map1.setLegacyName("居家助餐喂食");
        map1.setNationalCode("01.02.008"); map1.setNationalName("协助进食/进水");
        CatalogMapping map2 = new CatalogMapping();
        map2.setId("MAP-002"); map2.setTenantId("T001"); map2.setCityCode("429005"); map2.setCityName("潜江市");
        map2.setLegacyCode("QJ-OLD-203"); map2.setLegacyName("床上体位护理");
        map2.setNationalCode("01.04.012"); map2.setNationalName("定时翻身拍背叩击");
        mappingRepo.saveAll(List.of(map1, map2));

        CommissionBill cb1 = new CommissionBill();
        cb1.setId("CBILL-001"); cb1.setTenantId("T001"); cb1.setBillNo("CB-202611-001");
        cb1.setBillingMonth("2026-11"); cb1.setChannelId("CH001"); cb1.setPromoterId("ST001"); cb1.setPromoterName("周丽");
        cb1.setSourceCommercialSettlementId("CS001"); cb1.setDistributableMargin(BigDecimal.valueOf(11970));
        cb1.setCommissionRate(BigDecimal.valueOf(0.12)); cb1.setQualityDeduction(BigDecimal.ZERO);
        cb1.setPayableAmount(BigDecimal.valueOf(1436.40)); cb1.setStatus("CONFIRMED");
        commissionBillRepo.save(cb1);

        FollowUpTask fu1 = new FollowUpTask();
        fu1.setId("FU001"); fu1.setTenantId("T001"); fu1.setTaskType("REASSESSMENT_DUE");
        fu1.setCustomerId("CU001"); fu1.setCustomerName("王秀兰");
        fu1.setDueDate(LocalDate.now().plusDays(15)); fu1.setOwnerName("陈静");
        fu1.setNote("失能评估到期前15天复评跟进"); fu1.setStatus("OPEN");
        FollowUpTask fu2 = new FollowUpTask();
        fu2.setId("FU002"); fu2.setTenantId("T001"); fu2.setTaskType("SELF_PAY_RENEWAL");
        fu2.setCustomerId("CU003"); fu2.setCustomerName("赵阿姨");
        fu2.setDueDate(LocalDate.now().plusDays(7)); fu2.setOwnerName("赵敏");
        fu2.setNote("自费康复增值包即将到期续约提醒"); fu2.setStatus("OPEN");
        followUpRepo.saveAll(List.of(fu1, fu2));

        ExceptionRecord ex1 = new ExceptionRecord();
        ex1.setId("EX001"); ex1.setTenantId("T001"); ex1.setCode("EX-1201-01");
        ex1.setWorkOrderId("W002"); ex1.setExceptionType("客户临时变更时间");
        ex1.setReporterName("周丽"); ex1.setCustomerName("王秀兰");
        ex1.setDetail("家属临时就医需顺延至下午15:00"); ex1.setMeasure("站长协调并保留原工单"); ex1.setStatus("OPEN");
        exceptionRepo.save(ex1);
    }
}
