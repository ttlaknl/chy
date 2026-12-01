package com.longcare.repository;
import com.longcare.domain.RegionalAdapterConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
public interface RegionalAdapterConfigRepository extends JpaRepository<RegionalAdapterConfig, String> {
    Optional<RegionalAdapterConfig> findByAdapterKey(String adapterKey);
}
