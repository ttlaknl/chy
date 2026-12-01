package com.longcare.repository;
import com.longcare.domain.QualityEvaluation;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface QualityEvaluationRepository extends JpaRepository<QualityEvaluation, String> {
    List<QualityEvaluation> findByTenantId(String tenantId);
}
