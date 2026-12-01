package com.longcare.repository;
import com.longcare.domain.AccompanyOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface AccompanyOrderRepository extends JpaRepository<AccompanyOrder, String> {
    List<AccompanyOrder> findByTenantId(String tenantId);
}
