package com.longcare.controller;

import com.longcare.common.ApiResponse;
import com.longcare.common.TenantContext;
import com.longcare.domain.Channel;
import com.longcare.domain.LeadRecord;
import com.longcare.domain.PromotionMaterial;
import com.longcare.domain.SelfPayItem;
import com.longcare.repository.ChannelRepository;
import com.longcare.repository.LeadRecordRepository;
import com.longcare.service.PromoAndLeadService;
import com.longcare.service.SelfPayAndInpatientService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class PromoAndPublicController {
    private final PromoAndLeadService promoService;
    private final SelfPayAndInpatientService selfPayService;
    private final ChannelRepository channelRepo;
    private final LeadRecordRepository leadRepo;

    public PromoAndPublicController(PromoAndLeadService promoService,
                                    SelfPayAndInpatientService selfPayService,
                                    ChannelRepository channelRepo,
                                    LeadRecordRepository leadRepo) {
        this.promoService = promoService;
        this.selfPayService = selfPayService;
        this.channelRepo = channelRepo;
        this.leadRepo = leadRepo;
    }

    @GetMapping("/promo/materials")
    public ApiResponse<List<PromotionMaterial>> listMaterials() {
        return ApiResponse.ok(promoService.listMaterials());
    }

    @PostMapping("/promo/materials")
    public ApiResponse<PromotionMaterial> createMaterial(@RequestBody PromotionMaterial req) {
        return ApiResponse.ok(promoService.createMaterial(req));
    }

    @PostMapping("/promo/materials/{id}/freeze")
    public ApiResponse<PromotionMaterial> freezeMaterial(@PathVariable String id) {
        return ApiResponse.ok(promoService.freezeMaterial(id));
    }

    @GetMapping("/promo/funnel")
    public ApiResponse<Map<String, Object>> getFunnel() {
        return ApiResponse.ok(promoService.getFunnelStats());
    }

    @GetMapping("/channels")
    public ApiResponse<List<Channel>> listChannels() {
        return ApiResponse.ok(channelRepo.findByTenantId(TenantContext.get().tenantId()));
    }

    @PostMapping("/channels")
    public ApiResponse<Channel> createChannel(@RequestBody Channel ch) {
        if (ch.getId() == null) ch.setId("CH-" + System.currentTimeMillis() % 10000);
        ch.setTenantId(TenantContext.get().tenantId());
        return ApiResponse.ok(channelRepo.save(ch));
    }

    @GetMapping("/leads")
    public ApiResponse<List<LeadRecord>> listLeads() {
        return ApiResponse.ok(leadRepo.findByTenantId(TenantContext.get().tenantId()));
    }

    @PostMapping("/public/promo/visit")
    public ApiResponse<Map<String, Object>> publicVisit(@RequestBody Map<String, String> body) {
        return ApiResponse.ok(promoService.recordVisit(
                body.get("shortCode"),
                body.get("visitorKey"),
                body.get("touchType")));
    }

    @PostMapping("/public/promo/lead")
    public ApiResponse<LeadRecord> publicLead(@RequestBody Map<String, String> body) {
        return ApiResponse.ok(promoService.submitPublicLead(
                body.get("shortCode"),
                body.get("name"),
                body.get("phone"),
                body.get("idNo"),
                body.get("remark"),
                body.get("attributionMode")));
    }

    @GetMapping("/public/price-list/{siteCode}")
    public ApiResponse<List<SelfPayItem>> publicPriceList(@PathVariable String siteCode) {
        return ApiResponse.ok(selfPayService.getPublicPriceList(siteCode));
    }
}
