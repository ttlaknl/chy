package com.longcare.repository;
import com.longcare.domain.Channel;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface ChannelRepository extends JpaRepository<Channel, String> {
    List<Channel> findByTenantId(String tenantId);
}
