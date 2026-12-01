package com.longcare.repository;
import com.longcare.domain.StaffScoreHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface StaffScoreHistoryRepository extends JpaRepository<StaffScoreHistory, String> {
    List<StaffScoreHistory> findByStaffIdOrderByCalculatedAtDesc(String staffId);
}
