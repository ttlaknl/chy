package com.longcare.repository;
import com.longcare.domain.ExceptionRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface ExceptionRecordRepository extends JpaRepository<ExceptionRecord, String> {
    List<ExceptionRecord> findByTenantIdOrderByCreatedAtDesc(String tenantId);
}
