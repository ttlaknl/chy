package com.longcare.repository;
import com.longcare.domain.BedsideHandover;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface BedsideHandoverRepository extends JpaRepository<BedsideHandover, String> {
    List<BedsideHandover> findByAccompanyOrderId(String accompanyOrderId);
    List<BedsideHandover> findByTenantId(String tenantId);
}
