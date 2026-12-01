package com.longcare.repository;
import com.longcare.domain.ApiGatewayEndpoint;
import org.springframework.data.jpa.repository.JpaRepository;
public interface ApiGatewayEndpointRepository extends JpaRepository<ApiGatewayEndpoint, String> {
}
