package com.longcare.repository;
import com.longcare.domain.StaffLevelRule;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
public interface StaffLevelRuleRepository extends JpaRepository<StaffLevelRule, String> {
    List<StaffLevelRule> findByTenantId(String tenantId);
    Optional<StaffLevelRule> findFirstByTenantIdAndStatusOrderByIdAsc(String tenantId, String status);
}
