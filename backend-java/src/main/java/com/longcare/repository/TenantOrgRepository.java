package com.longcare.repository;
import com.longcare.domain.TenantOrg;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface TenantOrgRepository extends JpaRepository<TenantOrg, String> {
    List<TenantOrg> findByTenantId(String tenantId);
}
