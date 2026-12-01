package com.longcare.repository;
import com.longcare.domain.ComplaintRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface ComplaintRecordRepository extends JpaRepository<ComplaintRecord, String> {
    List<ComplaintRecord> findByTenantIdOrderByCreatedAtDesc(String tenantId);
}
