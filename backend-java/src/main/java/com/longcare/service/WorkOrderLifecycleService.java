package com.longcare.service;

import com.longcare.common.BusinessException;
import com.longcare.common.GmCryptoService;
import com.longcare.common.TenantAccessGuard;
import com.longcare.common.TenantContext;
import com.longcare.domain.*;
import com.longcare.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

@Service
public class WorkOrderLifecycleService {
    private final WorkOrderRepository workOrderRepo;
    private final WorkOrderItemRepository workOrderItemRepo;
    private final EvidenceFileRepository evidenceFileRepo;
    private final EvidenceMediaRepository evidenceMediaRepo;
    private final CarePlanRepository planRepo;
    private final CareReceiverRepository customerRepo;
    private final CatalogItemRepository catalogRepo;
    private final StaffRepository staffRepo;
    private final StaffCertificationRepository certRepo;
    private final QcAlertRepository qcAlertRepo;
    private final CatalogAndPolicyService policyService;
    private final StaffAndCertService staffService;
    private final CustomerClinicalService clinicalService;
    private final TenantAccessGuard tenantAccessGuard;
    private final GmCryptoService gmCryptoService;
    private final AuditService auditService;

    public WorkOrderLifecycleService(WorkOrderRepository workOrderRepo,
                                     WorkOrderItemRepository workOrderItemRepo,
                                     EvidenceFileRepository evidenceFileRepo,
                                     EvidenceMediaRepository evidenceMediaRepo,
                                     CarePlanRepository planRepo,
                                     CareReceiverRepository customerRepo,
                                     CatalogItemRepository catalogRepo,
                                     StaffRepository staffRepo,
                                     StaffCertificationRepository certRepo,
                                     QcAlertRepository qcAlertRepo,
                                     CatalogAndPolicyService policyService,
                                     StaffAndCertService staffService,
                                     CustomerClinicalService clinicalService,
                                     TenantAccessGuard tenantAccessGuard,
                                     GmCryptoService gmCryptoService,
                                     AuditService auditService) {
        this.workOrderRepo = workOrderRepo;
        this.workOrderItemRepo = workOrderItemRepo;
        this.evidenceFileRepo = evidenceFileRepo;
        this.evidenceMediaRepo = evidenceMediaRepo;
        this.planRepo = planRepo;
        this.customerRepo = customerRepo;
        this.catalogRepo = catalogRepo;
        this.staffRepo = staffRepo;
        this.certRepo = certRepo;
        this.qcAlertRepo = qcAlertRepo;
        this.policyService = policyService;
        this.staffService = staffService;
        this.clinicalService = clinicalService;
        this.tenantAccessGuard = tenantAccessGuard;
        this.gmCryptoService = gmCryptoService;
        this.auditService = auditService;
    }

    public List<WorkOrder> listWorkOrders() {
        TenantContext.TenantInfo ctx = TenantContext.get();
        return workOrderRepo.findByTenantId(ctx.tenantId()).stream()
                .filter(w -> {
                    if ("FRANCHISEE".equalsIgnoreCase(ctx.role())) return ctx.orgId().equals(w.getOrgId());
                    if ("SITE_MANAGER".equalsIgnoreCase(ctx.role()) && !"ALL".equalsIgnoreCase(ctx.siteId())) {
                        return ctx.siteId().equals(w.getSiteId());
                    }
                    return true;
                }).toList();
    }

    public Map<String, Object> getWorkOrderDetail(String workOrderId) {
        WorkOrder wo = getOrderChecked(workOrderId);
        List<WorkOrderItem> items = workOrderItemRepo.findByWorkOrderId(workOrderId);
        List<EvidenceFile> evidences = evidenceFileRepo.findByWorkOrderIdOrderByCreatedAtAsc(workOrderId);
        return Map.of("workOrder", wo, "items", items, "evidences", evidences);
    }

    public List<Map<String, Object>> recommendCandidates(String customerId, List<String> itemCodes) {
        CareReceiver customer = clinicalService.getCustomer(customerId);
        if ("HOSPITALIZED_PAUSED".equalsIgnoreCase(customer.getStatus())) {
            throw new BusinessException("HOSPITAL_MELT_FUSE", "参保人当前处于住院熔断暂停状态，禁止排班派单");
        }
        Set<String> requiredTypes = resolveRequiredServiceTypes(itemCodes);
        List<Staff> allStaff = staffRepo.findByTenantIdAndRoleType(customer.getTenantId(), "CAREGIVER");
        LocalDate today = LocalDate.now();
        List<Map<String, Object>> scored = new ArrayList<>();

        for (Staff s : allStaff) {
            if (!"ELIGIBLE".equalsIgnoreCase(s.getDispatchStatus())) continue;
            List<StaffCertification> certs = certRepo.findByStaffId(s.getId());
            boolean qualified = requiredTypes.stream().allMatch(rt ->
                    certs.stream().anyMatch(c -> rt.equalsIgnoreCase(c.getServiceType()) && !c.getExpireDate().isBefore(today)));
            if (!qualified) continue;

            double residentScore = customer.getSiteId().equals(s.getSiteId()) ? 40.0 : 20.0;
            boolean hasCoords = customer.getLat() != null && customer.getLng() != null && s.getHomeLat() != null && s.getHomeLng() != null;
            double distKm = hasCoords ? haversineKm(customer.getLat(), customer.getLng(), s.getHomeLat(), s.getHomeLng()) : 99.0;
            double distScore = hasCoords ? Math.max(0.0, 40.0 - distKm * 4.0) : 0.0;
            double hours = s.getMonthlyHours() == null ? 0.0 : s.getMonthlyHours().doubleValue();
            double balanceScore = Math.max(0.0, 20.0 - hours * 0.1);
            double total = Math.round((residentScore + distScore + balanceScore) * 100.0) / 100.0;

            scored.add(Map.of(
                    "staffId", s.getId(),
                    "staffName", s.getName(),
                    "ratingLevel", s.getRatingLevel(),
                    "distanceKm", Math.round(distKm * 10.0) / 10.0,
                    "monthlyHours", hours,
                    "matchScore", total
            ));
        }
        scored.sort((a, b) -> Double.compare((Double) b.get("matchScore"), (Double) a.get("matchScore")));
        return scored.stream().limit(3).toList();
    }

    @Transactional
    public Map<String, Object> createFromPlan(String planId, String staffId, Instant scheduledStart) {
        CarePlan plan = planRepo.findById(planId)
                .orElseThrow(() -> new BusinessException("NOT_FOUND", "护理服务计划不存在"));
        tenantAccessGuard.assertAccess(plan.getTenantId(), plan.getOrgId(), plan.getSiteId());

        if (!"THREE_PARTY_SIGNED".equalsIgnoreCase(plan.getSignStatus())) {
            throw new BusinessException("PLAN_NOT_SIGNED",
                    "合规拦截：未完成参保人/监护人、长护专员、机构三方签字确认的护理计划表不可生成可执行工单");
        }

        CareReceiver customer = clinicalService.getCustomer(plan.getCustomerId());
        if ("HOSPITALIZED_PAUSED".equalsIgnoreCase(customer.getStatus())) {
            throw new BusinessException("HOSPITAL_MELT_FUSE", "参保人住院暂停状态中，拦截生成长护险服务工单");
        }

        List<String> codes = clinicalService.parseCodes(plan.getItemsJson());
        List<CatalogItem> catalogItems = new ArrayList<>();
        Set<String> requiredTypes = new HashSet<>();
        for (String code : codes) {
            CatalogItem ci = catalogRepo.findByCode(code)
                    .orElseThrow(() -> new BusinessException("INVALID_CATALOG_CODE", "目录编码不存在：" + code));
            if (Boolean.TRUE.equals(ci.getRequiresDoctorOrder())
                    && (isBlank(plan.getClinicalIndication()) || isBlank(plan.getDoctorOrderRef()))) {
                throw new BusinessException("MEDICAL_ORDER_REQUIRED", "医疗护理项目缺少临床指征或有效医嘱");
            }
            catalogItems.add(ci);
            requiredTypes.add(mapCategoryToServiceType(ci.getCategory()));
        }

        String assignedStaffName = null;
        String initialStatus = "PENDING_DISPATCH";
        if (staffId != null && !staffId.isBlank()) {
            staffService.assertQualifiedForServices(staffId, requiredTypes);
            Staff staff = staffRepo.findById(staffId).orElseThrow();
            assignedStaffName = staff.getName();
            initialStatus = "DISPATCHED";
        }

        CityPolicy policy = policyService.getActivePolicy(customer.getTenantId());
        String woId = "WO-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        WorkOrder wo = new WorkOrder();
        wo.setId(woId);
        wo.setTenantId(customer.getTenantId());
        wo.setOrgId(customer.getOrgId());
        wo.setSiteId(customer.getSiteId());
        wo.setOrderNo("WO-" + System.currentTimeMillis() % 1000000);
        wo.setPlanId(plan.getId());
        wo.setCustomerId(customer.getId());
        wo.setCustomerName(customer.getName());
        wo.setStaffId(staffId);
        wo.setStaffName(assignedStaffName);
        wo.setFundingType(customer.getFundingType());
        wo.setScheduledStart(scheduledStart == null ? Instant.now() : scheduledStart);
        wo.setScheduledEnd(wo.getScheduledStart().plusSeconds(3600));
        wo.setPaperQrCode("QR-" + wo.getId());
        wo.setStatus(initialStatus);
        workOrderRepo.save(wo);

        // 执行期快照冻结：写入 work_order_item，后续目录与政策修改不影响历史工单 (AC-25)
        List<WorkOrderItem> savedItems = new ArrayList<>();
        for (CatalogItem ci : catalogItems) {
            WorkOrderItem item = new WorkOrderItem();
            item.setId("WOI-" + UUID.randomUUID().toString().substring(0, 8));
            item.setTenantId(wo.getTenantId());
            item.setWorkOrderId(wo.getId());
            item.setItemCode(ci.getCode());
            item.setItemName(ci.getName());
            item.setSopSnapshotJson(ci.getSopJson());
            item.setUnitPrice(ci.getReferencePrice());
            item.setPolicyVersion(policy.getPolicyVersion());
            item.setRequiresDoctorOrder(ci.getRequiresDoctorOrder());
            item.setClinicalIndication(plan.getClinicalIndication());
            item.setDoctorOrderRef(plan.getDoctorOrderRef());
            savedItems.add(workOrderItemRepo.save(item));
        }
        return Map.of("workOrder", wo, "items", savedItems);
    }

    @Transactional
    public WorkOrder acceptOrder(String workOrderId) {
        WorkOrder wo = getOrderChecked(workOrderId);
        wo.setStatus("ACCEPTED");
        return workOrderRepo.save(wo);
    }

    @Transactional
    public WorkOrder checkIn(String workOrderId, Double lat, Double lng, String watermarkHash, Long monotonicClockMs) {
        if (lat == null || lng == null || (lat == 0.0 && lng == 0.0)) {
            throw new BusinessException("INVALID_GPS_COORDINATES", "签到必须上传有效设备定位经纬度");
        }
        WorkOrder wo = getOrderChecked(workOrderId);
        CareReceiver customer = clinicalService.getCustomer(wo.getCustomerId());
        if ("HOSPITALIZED_PAUSED".equalsIgnoreCase(customer.getStatus())) {
            throw new BusinessException("HOSPITAL_MELT_FUSE", "参保人住院熔断中，禁止签到");
        }
        if (customer.getLat() == null || customer.getLng() == null) {
            throw new BusinessException("CUSTOMER_COORDINATES_MISSING", "客户档案未维护电子围栏中心坐标");
        }
        double distKm = haversineKm(customer.getLat(), customer.getLng(), lat, lng);
        boolean geofenceOk = distKm <= 0.5;
        wo.setGeofencePassed(geofenceOk);
        wo.setCheckInTime(Instant.now());
        wo.setWatermarkPhotoHash(isBlank(watermarkHash) ? gmCryptoService.sm3Hex(workOrderId + ":CHECKIN:" + System.currentTimeMillis()) : watermarkHash);
        wo.setStatus("IN_PROGRESS");
        workOrderRepo.save(wo);

        saveEvidence(wo, "CHECKIN_PHOTO", lat, lng, System.currentTimeMillis(), monotonicClockMs, wo.getWatermarkPhotoHash(), null, false);
        return wo;
    }

    @Transactional
    public WorkOrder checkOut(String workOrderId, String sopCompletedJson, String vitalsJson, String watermarkHash, Integer durationMinutes) {
        WorkOrder wo = getOrderChecked(workOrderId);
        wo.setCheckOutTime(Instant.now());
        wo.setDurationMinutes(durationMinutes == null ? 0 : durationMinutes);
        wo.setSopCompletedJson(sopCompletedJson);
        wo.setVitalsJson(vitalsJson);
        if (!isBlank(watermarkHash)) wo.setWatermarkPhotoHash(watermarkHash);
        wo.setStatus("SIGN_PENDING");
        workOrderRepo.save(wo);

        saveEvidence(wo, "WATERMARK_PHOTO", null, null, System.currentTimeMillis(), null,
                gmCryptoService.sm3Hex(workOrderId + ":CHECKOUT:" + String.valueOf(wo.getSopCompletedJson())), null, false);
        return wo;
    }

    @Transactional
    public WorkOrder confirmDualTrack(String workOrderId, String signTrack, String signerId, String signerRole,
                                      String paperQrCode, Long capturedAtEpochMs) {
        WorkOrder wo = getOrderChecked(workOrderId);
        if ("CAREGIVER".equalsIgnoreCase(signerRole) || (wo.getStaffId() != null && wo.getStaffId().equals(signerId))) {
            throw new BusinessException("SELF_SIGN_FORBIDDEN", "合规拦截：严禁长护师代签服务记录单，必须由参保人或家属本人确认");
        }
        if ("PAPER_QR".equalsIgnoreCase(signTrack)) {
            if (isBlank(paperQrCode) || (!paperQrCode.contains(wo.getId()) && !paperQrCode.contains(wo.getOrderNo()))) {
                throw new BusinessException("PAPER_QR_MISMATCH", "纸质签字单校验失败：拍摄二维码与当前工单号不匹配");
            }
            if (capturedAtEpochMs != null && Math.abs(System.currentTimeMillis() - capturedAtEpochMs) > 24 * 3600 * 1000L) {
                throw new BusinessException("PAPER_QR_EXPIRED_WINDOW", "纸质单现场拍摄时间超出有效时间窗");
            }
            wo.setPaperQrCode(paperQrCode);
            saveEvidence(wo, "PAPER_QR_RECEIPT", null, null, System.currentTimeMillis(), null,
                    gmCryptoService.sm3Hex(paperQrCode + ":" + workOrderId), null, false);
        } else {
            signTrack = "ELECTRONIC";
            String sigDigest = gmCryptoService.sm2Sign(workOrderId + ":" + signerId + ":" + System.currentTimeMillis());
            saveEvidence(wo, "ELECTRONIC_SIGN", null, null, System.currentTimeMillis(), null, sigDigest, null, false);
        }
        wo.setSignTrack(signTrack);
        wo.setSignerId(signerId);
        wo.setStatus("QC_AUDITING");
        workOrderRepo.save(wo);
        return runAutoQc(wo.getId());
    }

    /**
     * 弱网防篡改离线补传校验 (FR-11 / AC-23)：
     * 校验设备单调时钟增量与系统时间漂移，并逐条校验 SM3 哈希链；异常直接转入 QC_RECTIFYING 并拦截自动入账。
     */
    public Map<String, Object> offlineSync(String workOrderId, List<Map<String, Object>> packets) {
        WorkOrder wo = getOrderChecked(workOrderId);
        if (packets == null || packets.isEmpty()) {
            throw new BusinessException("EMPTY_OFFLINE_PACKETS", "离线补传数据包为空");
        }

        String prevHash = "GENESIS";
        long prevMonotonic = -1L;
        long prevReportedEpoch = -1L;
        String anomalyReason = null;

        for (Map<String, Object> pkt : packets) {
            long monotonicMs = ((Number) pkt.getOrDefault("monotonicClockMs", 0L)).longValue();
            long clientEpochMs = ((Number) pkt.getOrDefault("clientEpochMs", 0L)).longValue();
            String payload = String.valueOf(pkt.getOrDefault("payload", ""));
            String providedHash = String.valueOf(pkt.getOrDefault("sm3Hash", ""));

            if (prevMonotonic >= 0) {
                long monoDelta = monotonicMs - prevMonotonic;
                long epochDelta = clientEpochMs - prevReportedEpoch;
                if (monoDelta <= 0 || Math.abs(epochDelta - monoDelta) > 60_000L) {
                    anomalyReason = "检测到设备单调时钟断层或系统时间被手动篡改（monoDelta=" + monoDelta + ", epochDelta=" + epochDelta + "）";
                    break;
                }
            }
            String expectedHash = gmCryptoService.sm3Hex(prevHash + "|" + monotonicMs + "|" + payload);
            if (!expectedHash.equalsIgnoreCase(providedHash)) {
                anomalyReason = "离线数据包 SM3 哈希链校验失败（数据疑似被篡改或重放）";
                break;
            }
            prevHash = expectedHash;
            prevMonotonic = monotonicMs;
            prevReportedEpoch = clientEpochMs;
        }

        if (anomalyReason != null) {
            wo.setOfflineSyncStatus("CLOCK_ANOMALY");
            wo.setStatus("QC_RECTIFYING");
            wo.setExceptionReason(anomalyReason);
            workOrderRepo.save(wo);

            QcAlert alert = new QcAlert();
            alert.setId("AL-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
            alert.setTenantId(wo.getTenantId());
            alert.setAlertType("弱网防篡改拦截");
            alert.setTargetRef(wo.getOrderNo());
            alert.setSource("SM3哈希链与单调时钟校验");
            alert.setStatus("OPEN");
            qcAlertRepo.save(alert);

            auditService.log(wo.getTenantId(), TenantContext.get().userId(),
                    "OFFLINE_SYNC", "TAMPER_BLOCKED", wo.getOrderNo() + ": " + anomalyReason, "BLOCKED");
            return Map.of("accepted", false, "status", wo.getStatus(), "offlineSyncStatus", wo.getOfflineSyncStatus(), "reason", anomalyReason);
        }

        for (Map<String, Object> pkt : packets) {
            long mono = ((Number) pkt.getOrDefault("monotonicClockMs", 0L)).longValue();
            String payload = String.valueOf(pkt.getOrDefault("payload", ""));
            String hash = String.valueOf(pkt.getOrDefault("sm3Hash", ""));
            saveEvidence(wo, "OFFLINE_EVENT", null, null, System.currentTimeMillis(), mono, hash, payload, false);
        }
        wo.setOfflineSyncStatus("VERIFIED");
        wo.setStatus("SIGN_PENDING");
        workOrderRepo.save(wo);
        return Map.of("accepted", true, "status", wo.getStatus(), "offlineSyncStatus", "VERIFIED", "syncedPackets", packets.size());
    }

    @Transactional
    public WorkOrder runAutoQc(String workOrderId) {
        WorkOrder wo = getOrderChecked(workOrderId);
        List<String> issues = new ArrayList<>();
        if (!Boolean.TRUE.equals(wo.getGeofencePassed())) issues.add("电子围栏定位未通过");
        if (wo.getCheckInTime() == null || wo.getCheckOutTime() == null) issues.add("缺少签到或签退打卡");
        if (isBlank(wo.getWatermarkPhotoHash())) issues.add("缺少服务器授时水印影像");
        if (isBlank(wo.getSopCompletedJson())) issues.add("缺少 SOP 执行勾选记录");
        if (isBlank(wo.getVitalsJson())) issues.add("缺少必填体征记录");
        if (isBlank(wo.getSignTrack()) || isBlank(wo.getSignerId())) issues.add("缺少家属/参保人双轨签字确认");
        if (wo.getDurationMinutes() == null || wo.getDurationMinutes() < 20) issues.add("实际服务时长不足最低要求");
        if ("CLOCK_ANOMALY".equalsIgnoreCase(wo.getOfflineSyncStatus())) issues.add("弱网单调时钟或哈希链异常");

        if (issues.isEmpty()) {
            wo.setDutyScore(BigDecimal.valueOf(95.00));
            wo.setStatus("PENDING_SETTLEMENT");
        } else {
            wo.setDutyScore(BigDecimal.valueOf(55.00));
            wo.setStatus("QC_RECTIFYING");
            wo.setExceptionReason(String.join("；", issues));
            QcAlert alert = new QcAlert();
            alert.setId("AL-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
            alert.setTenantId(wo.getTenantId());
            alert.setAlertType("五层证据链缺失");
            alert.setTargetRef(wo.getOrderNo() + " (" + wo.getExceptionReason() + ")");
            alert.setSource("100%机审引擎");
            alert.setStatus("OPEN");
            qcAlertRepo.save(alert);
        }
        return workOrderRepo.save(wo);
    }

    public WorkOrder reportException(String workOrderId, String reason) {
        WorkOrder wo = getOrderChecked(workOrderId);
        wo.setExceptionReason(reason);
        wo.setStatus("EXCEPTION_REVIEW");
        return workOrderRepo.save(wo);
    }

    private WorkOrder getOrderChecked(String workOrderId) {
        WorkOrder wo = workOrderRepo.findById(workOrderId)
                .orElseThrow(() -> new BusinessException("NOT_FOUND", "服务工单不存在：" + workOrderId));
        tenantAccessGuard.assertAccess(wo.getTenantId(), wo.getOrgId(), wo.getSiteId());
        return wo;
    }

    private void saveEvidence(WorkOrder wo, String type, Double lat, Double lng, long serverTs,
                              Long monoMs, String sm3Hash, String prevHash, boolean anomaly) {
        EvidenceFile ef = new EvidenceFile();
        ef.setId("EV-" + UUID.randomUUID().toString().substring(0, 8));
        ef.setTenantId(wo.getTenantId());
        ef.setWorkOrderId(wo.getId());
        ef.setEvidenceType(type);
        ef.setLat(lat);
        ef.setLng(lng);
        ef.setServerTimestamp(serverTs);
        ef.setMonotonicClockMs(monoMs);
        ef.setSm3Hash(sm3Hash);
        ef.setPrevSm3Hash(prevHash);
        ef.setClockAnomaly(anomaly);
        ef.setBeaconMac(null); // P1 IoT 扩展字段保留为空
        evidenceFileRepo.save(ef);

        EvidenceMedia media = new EvidenceMedia();
        media.setId("MED-" + UUID.randomUUID().toString().substring(0, 8));
        media.setTenantId(wo.getTenantId());
        media.setEvidenceFileId(ef.getId());
        media.setBucketPrefix("tenant-" + wo.getTenantId() + "/evidence");
        media.setObjectKey(wo.getOrderNo() + "/" + ef.getId() + ".dat");
        media.setMediaCategory("PERFORMANCE_EVIDENCE");
        media.setRetentionDays(5475); // 15年冷归档
        evidenceMediaRepo.save(media);
    }

    private Set<String> resolveRequiredServiceTypes(List<String> itemCodes) {
        Set<String> set = new HashSet<>();
        if (itemCodes == null) return set;
        for (String code : itemCodes) {
            catalogRepo.findByCode(code).ifPresent(ci -> set.add(mapCategoryToServiceType(ci.getCategory())));
        }
        return set;
    }

    private String mapCategoryToServiceType(String category) {
        if (category != null && category.contains("医疗")) return "MEDICAL_CARE";
        return "LIFE_CARE";
    }

    private double haversineKm(Double lat1, Double lng1, Double lat2, Double lng2) {
        if (lat1 == null || lng1 == null || lat2 == null || lng2 == null) {
            throw new BusinessException("INVALID_GPS_COORDINATES", "缺少有效定位坐标");
        }
        double r = 6371.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return r * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    private boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
