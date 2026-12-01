package com.longcare.repository;
import com.longcare.domain.CommissionRule;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface CommissionRuleRepository extends JpaRepository<CommissionRule, String> {
    List<CommissionRule> findByTenantId(String tenantId);
}
