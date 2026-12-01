package com.longcare.repository;
import com.longcare.domain.CityPolicy;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
public interface CityPolicyRepository extends JpaRepository<CityPolicy, String> {
    List<CityPolicy> findByTenantId(String tenantId);
    Optional<CityPolicy> findFirstByTenantIdAndStatusOrderByIdAsc(String tenantId, String status);
}
