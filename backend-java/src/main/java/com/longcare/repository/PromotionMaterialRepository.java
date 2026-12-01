package com.longcare.repository;
import com.longcare.domain.PromotionMaterial;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
public interface PromotionMaterialRepository extends JpaRepository<PromotionMaterial, String> {
    List<PromotionMaterial> findByTenantId(String tenantId);
    Optional<PromotionMaterial> findByShortCode(String shortCode);
}
