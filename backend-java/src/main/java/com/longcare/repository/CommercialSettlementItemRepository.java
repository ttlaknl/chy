package com.longcare.repository;
import com.longcare.domain.CommercialSettlementItem;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface CommercialSettlementItemRepository extends JpaRepository<CommercialSettlementItem, String> {
    List<CommercialSettlementItem> findBySettlementId(String settlementId);
}
