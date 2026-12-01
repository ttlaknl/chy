package com.longcare.repository;
import com.longcare.domain.TrainingRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface TrainingRecordRepository extends JpaRepository<TrainingRecord, String> {
    List<TrainingRecord> findByTenantId(String tenantId);
}
