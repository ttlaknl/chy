package com.longcare.repository;
import com.longcare.domain.ContractRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface ContractRecordRepository extends JpaRepository<ContractRecord, String> {
    List<ContractRecord> findByTenantId(String tenantId);
}
