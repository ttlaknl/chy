package com.longcare.repository;
import com.longcare.domain.CareReceiver;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface CareReceiverRepository extends JpaRepository<CareReceiver, String> {
    List<CareReceiver> findByTenantId(String tenantId);
}
