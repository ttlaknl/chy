package com.longcare.repository;
import com.longcare.domain.QcRule;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface QcRuleRepository extends JpaRepository<QcRule, String> {
    List<QcRule> findByTenantId(String tenantId);
}
