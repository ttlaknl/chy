package com.longcare.repository;
import com.longcare.domain.CommissionBill;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface CommissionBillRepository extends JpaRepository<CommissionBill, String> {
    List<CommissionBill> findByTenantIdOrderByCreatedAtDesc(String tenantId);
}
