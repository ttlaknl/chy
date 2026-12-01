package com.longcare.repository;
import com.longcare.domain.SysUserAccount;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
public interface SysUserAccountRepository extends JpaRepository<SysUserAccount, String> {
    List<SysUserAccount> findByTenantIdOrderBySortOrderAsc(String tenantId);
    Optional<SysUserAccount> findFirstByRoleAndStatusOrderBySortOrderAsc(String role, String status);
}
