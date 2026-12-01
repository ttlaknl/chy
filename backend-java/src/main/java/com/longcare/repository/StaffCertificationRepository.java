package com.longcare.repository;
import com.longcare.domain.StaffCertification;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface StaffCertificationRepository extends JpaRepository<StaffCertification, String> {
    List<StaffCertification> findByTenantId(String tenantId);
    List<StaffCertification> findByStaffId(String staffId);
}
