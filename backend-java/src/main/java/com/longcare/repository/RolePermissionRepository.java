package com.longcare.repository;
import com.longcare.domain.RolePermission;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface RolePermissionRepository extends JpaRepository<RolePermission, String> {
    List<RolePermission> findByTenantId(String tenantId);
}
