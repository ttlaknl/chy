package com.longcare.repository;
import com.longcare.domain.ClearingInstruction;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface ClearingInstructionRepository extends JpaRepository<ClearingInstruction, String> {
    List<ClearingInstruction> findByTenantIdOrderByCreatedAtDesc(String tenantId);
}
