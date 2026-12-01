package com.longcare.repository;
import com.longcare.domain.LeadRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
public interface LeadRecordRepository extends JpaRepository<LeadRecord, String> {
    List<LeadRecord> findByTenantId(String tenantId);
    Optional<LeadRecord> findFirstByTenantIdAndPhoneMasked(String tenantId, String phoneMasked);
    Optional<LeadRecord> findFirstByTenantIdAndPhoneEncrypted(String tenantId, String phoneEncrypted);
    Optional<LeadRecord> findFirstByTenantIdAndIdNoHash(String tenantId, String idNoHash);
}
