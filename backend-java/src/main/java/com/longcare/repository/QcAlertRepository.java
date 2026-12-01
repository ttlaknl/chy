package com.longcare.repository;
import com.longcare.domain.QcAlert;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface QcAlertRepository extends JpaRepository<QcAlert, String> {
    List<QcAlert> findByTenantIdOrderByCreatedAtDesc(String tenantId);
}
