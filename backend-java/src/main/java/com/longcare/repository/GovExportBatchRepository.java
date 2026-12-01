package com.longcare.repository;
import com.longcare.domain.GovExportBatch;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface GovExportBatchRepository extends JpaRepository<GovExportBatch, String> {
    List<GovExportBatch> findByTenantIdOrderByExportedAtDesc(String tenantId);
}
