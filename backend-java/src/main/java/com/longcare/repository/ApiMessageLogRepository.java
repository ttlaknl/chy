package com.longcare.repository;
import com.longcare.domain.ApiMessageLog;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface ApiMessageLogRepository extends JpaRepository<ApiMessageLog, String> {
    List<ApiMessageLog> findByTenantIdOrderByCreatedAtDesc(String tenantId);
}
