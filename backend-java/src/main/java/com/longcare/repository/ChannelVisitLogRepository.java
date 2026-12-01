package com.longcare.repository;
import com.longcare.domain.ChannelVisitLog;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface ChannelVisitLogRepository extends JpaRepository<ChannelVisitLog, String> {
    List<ChannelVisitLog> findByMaterialId(String materialId);
    boolean existsByMaterialIdAndVisitorKey(String materialId, String visitorKey);
    List<ChannelVisitLog> findByTenantId(String tenantId);
}
