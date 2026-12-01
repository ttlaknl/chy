package com.longcare.repository;
import com.longcare.domain.CommercialSettlement;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface CommercialSettlementRepository extends JpaRepository<CommercialSettlement, String> {
    List<CommercialSettlement> findByTenantId(String tenantId);
}
