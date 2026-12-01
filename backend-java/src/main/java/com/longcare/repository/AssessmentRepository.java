package com.longcare.repository;
import com.longcare.domain.Assessment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface AssessmentRepository extends JpaRepository<Assessment, String> {
    List<Assessment> findByTenantId(String tenantId);
    List<Assessment> findByCustomerId(String customerId);
}
