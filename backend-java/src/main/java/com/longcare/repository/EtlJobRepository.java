package com.longcare.repository;
import com.longcare.domain.EtlJob;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface EtlJobRepository extends JpaRepository<EtlJob, String> {
    List<EtlJob> findByTenantId(String tenantId);
}
