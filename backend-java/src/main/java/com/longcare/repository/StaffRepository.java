package com.longcare.repository;
import com.longcare.domain.Staff;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface StaffRepository extends JpaRepository<Staff, String> {
    List<Staff> findByTenantId(String tenantId);
    List<Staff> findByTenantIdAndRoleType(String tenantId, String roleType);
}
