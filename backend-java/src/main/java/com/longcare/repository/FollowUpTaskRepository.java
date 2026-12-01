package com.longcare.repository;
import com.longcare.domain.FollowUpTask;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface FollowUpTaskRepository extends JpaRepository<FollowUpTask, String> {
    List<FollowUpTask> findByTenantIdOrderByDueDateAsc(String tenantId);
}
