package com.longcare.repository;
import com.longcare.domain.WorkOrderItem;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface WorkOrderItemRepository extends JpaRepository<WorkOrderItem, String> {
    List<WorkOrderItem> findByWorkOrderId(String workOrderId);
}
