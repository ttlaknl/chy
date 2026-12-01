package com.longcare.repository;
import com.longcare.domain.SelfPayItem;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface SelfPayItemRepository extends JpaRepository<SelfPayItem, String> {
    List<SelfPayItem> findByTenantId(String tenantId);
    boolean existsByTenantIdAndName(String tenantId, String name);
}
