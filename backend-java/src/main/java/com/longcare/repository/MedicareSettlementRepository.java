package com.longcare.repository;
import com.longcare.domain.MedicareSettlement;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface MedicareSettlementRepository extends JpaRepository<MedicareSettlement, String> {
    List<MedicareSettlement> findByTenantId(String tenantId);
}
