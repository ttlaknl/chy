package com.longcare.repository;
import com.longcare.domain.CatalogItem;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
public interface CatalogItemRepository extends JpaRepository<CatalogItem, String> {
    Optional<CatalogItem> findByCode(String code);
    boolean existsByName(String name);
}
