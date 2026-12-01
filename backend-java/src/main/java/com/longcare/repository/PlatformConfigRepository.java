package com.longcare.repository;
import com.longcare.domain.PlatformConfig;
import org.springframework.data.jpa.repository.JpaRepository;
public interface PlatformConfigRepository extends JpaRepository<PlatformConfig, String> {
}
