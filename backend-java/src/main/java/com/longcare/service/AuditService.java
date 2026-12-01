package com.longcare.service;

import com.longcare.common.GmCryptoService;
import com.longcare.domain.ApiMessageLog;
import com.longcare.domain.AuditLog;
import com.longcare.repository.ApiMessageLogRepository;
import com.longcare.repository.AuditLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
public class AuditService {
    private final AuditLogRepository auditLogRepo;
    private final ApiMessageLogRepository apiMessageLogRepo;
    private final GmCryptoService gmCryptoService;

    public AuditService(AuditLogRepository auditLogRepo,
                        ApiMessageLogRepository apiMessageLogRepo,
                        GmCryptoService gmCryptoService) {
        this.auditLogRepo = auditLogRepo;
        this.apiMessageLogRepo = apiMessageLogRepo;
        this.gmCryptoService = gmCryptoService;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void log(String tenantId, String operatorId, String module, String action, String detail, String result) {
        AuditLog log = new AuditLog();
        log.setId("AU-" + UUID.randomUUID().toString().substring(0, 8));
        log.setTenantId(tenantId);
        log.setOperatorId(operatorId);
        log.setModule(module);
        log.setAction(action);
        log.setDetail(detail);
        log.setResult(result);
        log.setCreatedAt(Instant.now());
        auditLogRepo.save(log);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logApiMessage(String tenantId, String interfaceCode, String direction, String receiver, String payload, String status) {
        ApiMessageLog msg = new ApiMessageLog();
        msg.setId("MSG-" + UUID.randomUUID().toString().substring(0, 8));
        msg.setTenantId(tenantId);
        msg.setInterfaceCode(interfaceCode);
        msg.setDirection(direction);
        msg.setReceiver(receiver);
        msg.setPayloadSm3(gmCryptoService.sm3Hex(payload));
        msg.setPayloadSnapshot(payload);
        msg.setStatus(status);
        msg.setCreatedAt(Instant.now());
        apiMessageLogRepo.save(msg);
    }
}
