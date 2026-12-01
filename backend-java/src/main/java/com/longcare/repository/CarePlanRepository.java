package com.longcare.repository;
import com.longcare.domain.CarePlan;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface CarePlanRepository extends JpaRepository<CarePlan, String> {
    List<CarePlan> findByTenantId(String tenantId);
}
