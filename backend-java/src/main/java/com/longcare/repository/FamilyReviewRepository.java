package com.longcare.repository;
import com.longcare.domain.FamilyReview;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface FamilyReviewRepository extends JpaRepository<FamilyReview, String> {
    List<FamilyReview> findByStaffId(String staffId);
    List<FamilyReview> findByTenantIdOrderByCreatedAtDesc(String tenantId);
}
