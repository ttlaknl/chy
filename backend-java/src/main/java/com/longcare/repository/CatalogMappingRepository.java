package com.longcare.repository;
import com.longcare.domain.CatalogMapping;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface CatalogMappingRepository extends JpaRepository<CatalogMapping, String> {
    List<CatalogMapping> findByTenantId(String tenantId);
}
