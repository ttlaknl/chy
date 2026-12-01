package com.longcare.repository;
import com.longcare.domain.WorkOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface WorkOrderRepository extends JpaRepository<WorkOrder, String> {
    List<WorkOrder> findByTenantId(String tenantId);
    List<WorkOrder> findByCustomerId(String customerId);
}
