package com.longcare.repository;
import com.longcare.domain.ReconciliationDispute;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface ReconciliationDisputeRepository extends JpaRepository<ReconciliationDispute, String> {
    List<ReconciliationDispute> findByTenantId(String tenantId);
}
