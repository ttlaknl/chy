package com.longcare.repository;
import com.longcare.domain.MedicareSettlementItem;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface MedicareSettlementItemRepository extends JpaRepository<MedicareSettlementItem, String> {
    List<MedicareSettlementItem> findBySettlementId(String settlementId);
}
