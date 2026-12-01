package com.longcare;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.longcare.common.GmCryptoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ComplianceAcceptanceTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private GmCryptoService gmCryptoService;

    @Test
    void ac01_national36CatalogAccuracyAndRejectNonStandardItem() throws Exception {
        mockMvc.perform(get("/api/catalog/items"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(36)))
                .andExpect(jsonPath("$.data[*].name", not(hasItem("鼻饲护理"))));

        Map<String, Object> badItem = Map.of(
                "code", "99.99.999",
                "name", "鼻饲护理",
                "category", "医疗护理类",
                "subCategory", "管道护理",
                "serviceContent", "非标准项目",
                "sopJson", "[]",
                "referencePrice", 50.0,
                "catalogVersion", "custom"
        );
        mockMvc.perform(post("/api/catalog/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(badItem)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("NON_STANDARD_CATALOG_ITEM"));
    }

    @Test
    void ac02_and_ac03_planSignatureAndMedicalOrderGuards() throws Exception {
        // AC-03: 医疗护理项目无临床指征与医嘱禁止写入计划
        Map<String, Object> badPlan = Map.of(
                "customerId", "CU001",
                "assessmentId", "AS001",
                "itemsJson", "[\"02.01.021\"]",
                "weeklyFrequency", 3
        );
        mockMvc.perform(post("/api/plans")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(badPlan)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MEDICAL_ORDER_REQUIRED"));

        // AC-02: 未三方签字的计划 PL002 不可生成可执行工单
        mockMvc.perform(post("/api/work-orders/from-plan/PL002")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"staffId\":\"ST001\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PLAN_NOT_SIGNED"));

        // 已三方签字的计划 PL001 可正常生成工单
        mockMvc.perform(post("/api/work-orders/from-plan/PL001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"staffId\":\"ST001\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.workOrder.status").value("DISPATCHED"))
                .andExpect(jsonPath("$.data.items", hasSize(2)));
    }

    @Test
    void ac04_roleMutexExpiredCertAndAssessmentGate() throws Exception {
        // 评估员与长护师角色物理互斥
        mockMvc.perform(post("/api/staff")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"兼职测试\",\"roleType\":\"ASSESSOR\",\"secondaryRole\":\"CAREGIVER\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ROLE_MUTEX_VIOLATION"));

        // 评估员 ST004 禁止派发护理工单
        mockMvc.perform(post("/api/work-orders/from-plan/PL001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"staffId\":\"ST004\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ROLE_MUTEX_VIOLATION"));

        // 证照过期的长护师 ST003 禁止派单
        mockMvc.perform(post("/api/work-orders/from-plan/PL001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"staffId\":\"ST003\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("STAFF_DISPATCH_FROZEN"));

        // 评估结论未送达前 (CU002 的 AS002 为 PENDING_REVIEW) 禁止签长护险服务协议
        mockMvc.perform(post("/api/contracts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerId\":\"CU002\",\"contractType\":\"长护险服务协议\",\"signTrack\":\"ELECTRONIC\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ASSESSMENT_NOT_DELIVERED"));
    }

    @Test
    void ac05_hospitalizationCircuitBreakerAndRestore() throws Exception {
        // 必须提供身份证号，缺失时拦截
        mockMvc.perform(post("/api/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"无证号测试\",\"fundingType\":\"MEDICARE\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ID_NO_REQUIRED"));

        // 创建新客户并派发一笔医保工单
        MvcResult custRes = mockMvc.perform(post("/api/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"周测试\",\"idNoEncrypted\":\"420105194801011234\",\"phoneEncrypted\":\"13800138999\",\"fundingType\":\"MEDICARE\",\"disabilityLevel\":\"中度\",\"lat\":30.553,\"lng\":114.219}"))
                .andExpect(status().isOk()).andReturn();
        String custId = objectMapper.readTree(custRes.getResponse().getContentAsString()).path("data").path("id").asText();

        MvcResult planRes = mockMvc.perform(post("/api/plans")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerId\":\"" + custId + "\",\"itemsJson\":\"[\\\"01.02.008\\\"]\",\"weeklyFrequency\":3,\"signStatus\":\"THREE_PARTY_SIGNED\"}"))
                .andExpect(status().isOk()).andReturn();
        String planId = objectMapper.readTree(planRes.getResponse().getContentAsString()).path("data").path("id").asText();

        mockMvc.perform(post("/api/work-orders/from-plan/" + planId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"staffId\":\"ST001\"}"))
                .andExpect(status().isOk());

        // 触发住院熔断
        mockMvc.perform(post("/api/customers/" + custId + "/hospitalization")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"急性肺炎住院\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("HOSPITALIZED_PAUSED"))
                .andExpect(jsonPath("$.data.pausedWorkOrders").value(1));

        // 住院期间再次从计划派单必须被熔断拦截
        mockMvc.perform(post("/api/work-orders/from-plan/" + planId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"staffId\":\"ST001\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("HOSPITAL_MELT_FUSE"));

        // 出院恢复
        mockMvc.perform(post("/api/customers/" + custId + "/discharge"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("ACTIVE"))
                .andExpect(jsonPath("$.data.restoredWorkOrders").value(1));
    }

    @Test
    void ac06_and_ac07_fiveLayerEvidenceAndDualTrackSignature() throws Exception {
        // W002 接单 -> 签到 -> 签退
        mockMvc.perform(post("/api/work-orders/W002/accept")).andExpect(status().isOk());
        mockMvc.perform(post("/api/work-orders/W002/check-in")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"lat\":30.553,\"lng\":114.219,\"monotonicClockMs\":5000}"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/work-orders/W002/check-out")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"durationMinutes\":38,\"sopCompletedJson\":\"[\\\"进食照护\\\"]\",\"vitalsJson\":\"{\\\"bp\\\":\\\"122/76\\\"}\"}"))
                .andExpect(status().isOk());

        // 禁止长护师代签
        mockMvc.perform(post("/api/work-orders/W002/confirm")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"signTrack\":\"ELECTRONIC\",\"signerId\":\"ST001\",\"signerRole\":\"CAREGIVER\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("SELF_SIGN_FORBIDDEN"));

        // 纸质二维码不匹配应拦截
        mockMvc.perform(post("/api/work-orders/W002/confirm")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"signTrack\":\"PAPER_QR\",\"signerId\":\"FAM-01\",\"signerRole\":\"FAMILY\",\"paperQrCode\":\"WRONG-QR\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PAPER_QR_MISMATCH"));

        // 正确纸质二维码确认 -> 进入机审并直达 PENDING_SETTLEMENT
        mockMvc.perform(post("/api/work-orders/W002/confirm")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"signTrack\":\"PAPER_QR\",\"signerId\":\"FAM-01\",\"signerRole\":\"FAMILY\",\"paperQrCode\":\"QR-W002-WO-20261201-002\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PENDING_SETTLEMENT"));
    }

    @Test
    void ac08_qualityEvaluationThresholdAndVetoDowngrade() throws Exception {
        // 创建临时长护师测试降级，避免影响其他用例对 ST001 的派单测试
        MvcResult stRes = mockMvc.perform(post("/api/staff")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"质控测试护理员\",\"roleType\":\"CAREGIVER\"}"))
                .andExpect(status().isOk()).andReturn();
        String stId = objectMapper.readTree(stRes.getResponse().getContentAsString()).path("data").path("id").asText();

        // A/B/C 任一低于 60% 判定 FAILED
        mockMvc.perform(post("/api/qc/evaluations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"workOrderId\":\"W001\",\"staffId\":\"" + stId + "\",\"catAScore\":80,\"catBScore\":58,\"catCScore\":90,\"vetoHit\":\"NONE\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.result").value("FAILED"));

        // 命中一票否决项直接 FAILED 并降级为 D 级暂停派单
        mockMvc.perform(post("/api/qc/evaluations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"workOrderId\":\"W001\",\"staffId\":\"" + stId + "\",\"catAScore\":95,\"catBScore\":95,\"catCScore\":95,\"vetoHit\":\"UNCERTIFIED_MEDICAL_CARE\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.result").value("FAILED"));

        mockMvc.perform(get("/api/staff"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.id=='" + stId + "')].ratingLevel").value(hasItem("D")))
                .andExpect(jsonPath("$.data[?(@.id=='" + stId + "')].dispatchStatus").value(hasItem("PAUSED")));
    }

    @Test
    void ac09_ac10_and_ac25_dualLedgerIsolationSnapshotFreezeAndCommissionGuard() throws Exception {
        // AC-25: 修改目录价格后，历史工单 W001 的快照单价保持 45.00 不变
        mockMvc.perform(patch("/api/catalog/items/CAT-008/price")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"referencePrice\":99.00}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/work-orders/W001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].unitPrice").value(45.0));

        // AC-09 / AC-25: 严禁将自费工单 W003 或院中陪护 IP001 写入医保基金账
        mockMvc.perform(post("/api/settlements/medicare")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"billingMonth\":\"2026-12\",\"workOrderIds\":[\"W003\"]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("DUAL_LEDGER_VIOLATION"));

        mockMvc.perform(post("/api/settlements/medicare")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"billingMonth\":\"2026-12\",\"workOrderIds\":[\"IP001\"]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("DUAL_LEDGER_VIOLATION"));

        // AC-10: 严禁创建以医保基金为基数的分润规则
        mockMvc.perform(post("/api/commissions/rules")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"违规基金返佣\",\"baseType\":\"MEDICARE_FUND\",\"rate\":0.10}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMISSION_BASE_FORBIDDEN"));
    }

    @Test
    void ac12_multiTenantRowIsolationAndAuditLog() throws Exception {
        // 站点 SITE-01 的站点管理员试图访问属于 SITE-02 的客户 CU003，必须被 403 拦截并写入审计日志
        mockMvc.perform(get("/api/customers/CU003")
                        .header("X-Tenant-Id", "T001")
                        .header("X-Org-Id", "O002")
                        .header("X-Site-Id", "SITE-01")
                        .header("X-User-Id", "site1_mgr")
                        .header("X-User-Role", "SITE_MANAGER"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("TENANT_ISOLATION_VIOLATION"));

        mockMvc.perform(get("/api/audit/logs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].action", hasItem("CROSS_SITE_ACCESS")));
    }

    @Test
    void ac14_and_ac16_independentRetentionAndUnidirectionalGovExport() throws Exception {
        // AC-14: 湖北留存年限 >=15，视频留存天数独立调整为 120
        mockMvc.perform(post("/api/policies")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"P001\",\"cityCode\":\"420100\",\"cityName\":\"武汉市（湖北样板）\",\"archiveRetentionYears\":15,\"videoRetentionDays\":120,\"policyVersion\":\"v2026.12\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.archiveRetentionYears").value(15))
                .andExpect(jsonPath("$.data.videoRetentionDays").value(120));

        // AC-16: IF-08 单向脱敏导出与报文留痕
        mockMvc.perform(post("/api/gov-export/batches")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"receiver\":\"武汉市医保监管平台\",\"authorizedFields\":[\"orderNo\",\"fundingType\",\"status\",\"maskedCustomer\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("EXPORTED"))
                .andExpect(jsonPath("$.data.payloadSnapshotJson", containsString("**")));
    }

    @Test
    void ac15_and_ac19_inpatientHandoverGateAndDischargeConversion() throws Exception {
        // 创造未确认的交接班记录，阻断下一班次签到
        mockMvc.perform(post("/api/inpatient/handovers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"accompanyOrderId\":\"IP001\",\"fromStaffId\":\"ST002\",\"toStaffId\":\"ST001\",\"vitalsNote\":\"正常\",\"riskNote\":\"防跌倒\",\"belongingsNote\":\"齐全\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/inpatient/orders/IP001/check-in-shift")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"staffId\":\"ST001\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("HANDOVER_NOT_CONFIRMED"));

        // 触发出院前7天高意向线索自动转化
        mockMvc.perform(post("/api/inpatient/check-discharge-conversion"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$.data[0].sourceType").value("INPATIENT_CONVERSION"));
    }

    @Test
    void ac20_selfPayGovernanceAndPublicPriceList() throws Exception {
        // 分站角色不可修改总部 HQ-001 价格
        mockMvc.perform(patch("/api/self-pay/items/SP001/price")
                        .header("X-User-Role", "SITE_MANAGER")
                        .header("X-Site-Id", "ST01")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"price\":199}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("HQ_ITEM_IMMUTABLE"));

        // 公开自费价目表 H5 接口可正常获取
        mockMvc.perform(get("/api/public/price-list/ST01"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].itemCode", hasItem("HQ-001")));
    }

    @Test
    void ac23_offlineMonotonicClockAndSm3HashChainTamperDetection() throws Exception {
        // 构建有效离线数据包
        String p1 = "{\"step\":1}";
        long m1 = 10000L;
        long t1 = 1796112000000L;
        String h1 = gmCryptoService.sm3Hex("GENESIS|" + m1 + "|" + p1);

        String p2 = "{\"step\":2}";
        long m2 = 40000L;
        long t2Tampered = t1 - 500000L; // 模拟手机系统时间被往回修改
        String h2 = gmCryptoService.sm3Hex(h1 + "|" + m2 + "|" + p2);

        Map<String, Object> tamperedBody = Map.of("packets", List.of(
                Map.of("monotonicClockMs", m1, "clientEpochMs", t1, "payload", p1, "sm3Hash", h1),
                Map.of("monotonicClockMs", m2, "clientEpochMs", t2Tampered, "payload", p2, "sm3Hash", h2)
        ));

        mockMvc.perform(post("/api/work-orders/W002/offline-sync")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(tamperedBody)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("OFFLINE_TAMPER_DETECTED"))
                .andExpect(jsonPath("$.data.status").value("QC_RECTIFYING"));
    }

    @Test
    void ac24_clearingTransitionDualFinanceReview() throws Exception {
        // CL002 经办人为 finance_op1，同一人复核必须被拦截
        mockMvc.perform(post("/api/clearing/instructions/CL002/finance-confirm")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reviewerId\":\"finance_op1\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("DUAL_REVIEW_SAME_OPERATOR"));

        // 不同复核人 finance_reviewer2 复核通过
        mockMvc.perform(post("/api/clearing/instructions/CL002/finance-confirm")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reviewerId\":\"finance_reviewer2\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("FINANCE_CONFIRMED"));
    }

    @Test
    void ac27_promoMaterialComplianceFreezeAndAttribution() throws Exception {
        // 1. 评估员与参保人本人禁止生成可分润推广码
        mockMvc.perform(post("/api/promo/materials")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"promoterId\":\"ST004\",\"promoterName\":\"吴医生\",\"promoterRole\":\"ASSESSOR\",\"materialType\":\"H5_QR\",\"landingScene\":\"评估申请\",\"commissionEligible\":true}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PROMO_COMMISSION_FORBIDDEN"));

        mockMvc.perform(post("/api/promo/materials")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"promoterId\":\"CU001\",\"promoterName\":\"王秀兰\",\"promoterRole\":\"INSURED_SELF\",\"materialType\":\"H5_QR\",\"landingScene\":\"转介\",\"commissionEligible\":true}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PROMO_COMMISSION_FORBIDDEN"));

        // 2. 冻结推广码 MAT-002 后，客户扫码仍可正常提交申请且剥离分润
        mockMvc.perform(post("/api/promo/materials/MAT-002/freeze"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("FROZEN"))
                .andExpect(jsonPath("$.data.commissionEligible").value(false));

        mockMvc.perform(post("/api/public/promo/visit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"shortCode\":\"WULI02\",\"visitorKey\":\"V-FROZEN-1\",\"touchType\":\"QR_SCAN\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.serviceEntryAvailable").value(true));

        MvcResult leadRes = mockMvc.perform(post("/api/public/promo/lead")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"shortCode\":\"WULI02\",\"name\":\"李大伯\",\"phone\":\"13512345678\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.commissionEligible").value(false))
                .andReturn();
        JsonNode leadNode = objectMapper.readTree(leadRes.getResponse().getContentAsString()).path("data");
        assertEquals("MAT-002", leadNode.path("sourceMaterialId").asText());

        // 3. 保护期内同一客户再扫正常推广码 QINGCHUAN01，默认 FIRST_TOUCH 不覆盖原归属
        mockMvc.perform(post("/api/public/promo/lead")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"shortCode\":\"QINGCHUAN01\",\"name\":\"李大伯\",\"phone\":\"13512345678\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.sourceMaterialId").value("MAT-002"));

        // 4. 查询转化漏斗
        mockMvc.perform(get("/api/promo/funnel"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalPv", greaterThan(0)))
                .andExpect(jsonPath("$.data.totalLeads", greaterThanOrEqualTo(3)));
    }

    @Test
    void dbDrivenAuthAccountsTrendsAdaptersAndScoreHistory() throws Exception {
        // 验证角色切换账号全部来自数据库 sys_user_account
        mockMvc.perform(get("/api/auth/accounts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(5)))
                .andExpect(jsonPath("$.data[0].role").value("HQ_ADMIN"));

        // 验证 7 日趋势由数据库聚合生成
        mockMvc.perform(get("/api/dashboard/overview"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.trend7Days", hasSize(7)))
                .andExpect(jsonPath("$.data.trend7Days[6].date").isNotEmpty());

        // 验证地方适配器与资格/住院查询源自数据库
        mockMvc.perform(get("/api/gateway/adapters"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(2)));

        mockMvc.perform(post("/api/gateway/adapter/wuhan/qualify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerId\":\"CU001\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.eligible").value(true))
                .andExpect(jsonPath("$.data.customerName").value("王秀兰"));

        // 验证长护师 6 维评分重算基于 DB 且留痕写入 staff_score_history
        mockMvc.perform(post("/api/staff/ST001/recalc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.ratingLevel").isNotEmpty());

        mockMvc.perform(get("/api/staff/ST001/score-history"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(greaterThanOrEqualTo(2))));
    }

    @Test
    void p02_fullPersistenceWorkflowsAndNotificationSummary() throws Exception {
        // 1. 地方目录映射 (须校验 nationalCode 在国标 36 项中存在)
        mockMvc.perform(get("/api/catalog/mappings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(greaterThanOrEqualTo(2))));

        mockMvc.perform(post("/api/catalog/mappings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cityCode\":\"510100\",\"cityName\":\"成都市\",\"legacyCode\":\"CD-101\",\"legacyName\":\"老年温水擦浴\",\"nationalCode\":\"01.02.008\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.nationalCode").value("01.02.008"));

        mockMvc.perform(post("/api/catalog/mappings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cityCode\":\"510100\",\"cityName\":\"成都市\",\"legacyCode\":\"CD-BAD\",\"legacyName\":\"非法项\",\"nationalCode\":\"NON-EXIST-999\"}"))
                .andExpect(status().isBadRequest());

        // 2. 长护师定级规则 DB 持久化 + 全员评分历史查询
        mockMvc.perform(get("/api/staff/level-rules"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value("SLR-001"));

        mockMvc.perform(post("/api/staff/level-rules")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"SLR-001\",\"cityCode\":\"420100\",\"ruleName\":\"标准6维加权定级规则V2\",\"dutyWeight\":0.30,\"evalWeight\":0.20,\"satisfactionWeight\":0.15,\"complaintWeight\":0.15,\"certTrainWeight\":0.10,\"volumeWeight\":0.10,\"thresholdA\":92.00,\"thresholdB\":82.00,\"thresholdC\":70.00,\"status\":\"ACTIVE\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.ruleName").value("标准6维加权定级规则V2"));

        mockMvc.perform(get("/api/staff/score-history"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", not(empty())));

        // 3. 分润账单生成 + 转清分指令 + 日终对账 + 差异申诉闭环
        mockMvc.perform(post("/api/commissions/bills/generate"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/commissions/bills"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", not(empty())));

        mockMvc.perform(post("/api/commissions/bills/CBILL-001/to-clearing"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("GENERATED"));

        mockMvc.perform(post("/api/reconciliation/run"))
                .andExpect(status().isOk());

        // 4. 抽检抽样 + 审计CSV导出 + FREEZE_CHANNEL 冻结高风险渠道物料
        mockMvc.perform(post("/api/qc/sample")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"count\":1}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/qc/report/export"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", containsString("text/csv")))
                .andExpect(content().string(containsString("类别,编号,目标/工单,详情/得分,结论/状态")));

        mockMvc.perform(post("/api/dashboard/alerts/AL001/dispatch")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"taskType\":\"FREEZE_CHANNEL\",\"handlerName\":\"风控专员\",\"targetMaterialId\":\"MAT-001\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("DISPATCHED"));

        mockMvc.perform(get("/api/promo/funnel"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.byChannel", not(empty())))
                .andExpect(jsonPath("$.data.materials[?(@.materialId=='MAT-001')].status", hasItem("FROZEN")));

        // 5. 异常台账 + 跟进扫描 + 实时通知摘要
        mockMvc.perform(post("/api/exceptions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"exceptionType\":\"服务超时\",\"workOrderId\":\"W001\",\"reporterName\":\"调度员\",\"customerName\":\"王秀兰\",\"detail\":\"测试用例超时异常\",\"measure\":\"改派备班\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("OPEN"));

        mockMvc.perform(post("/api/follow-ups/scan"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/follow-ups"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(greaterThanOrEqualTo(2))));

        mockMvc.perform(get("/api/notifications/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").isNumber());
    }
}
