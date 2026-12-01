package com.longcare.repository;
import com.longcare.domain.EvidenceMedia;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface EvidenceMediaRepository extends JpaRepository<EvidenceMedia, String> {
    List<EvidenceMedia> findByEvidenceFileId(String evidenceFileId);
}
