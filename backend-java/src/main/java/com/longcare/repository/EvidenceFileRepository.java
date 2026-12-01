package com.longcare.repository;
import com.longcare.domain.EvidenceFile;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface EvidenceFileRepository extends JpaRepository<EvidenceFile, String> {
    List<EvidenceFile> findByWorkOrderIdOrderByCreatedAtAsc(String workOrderId);
}
