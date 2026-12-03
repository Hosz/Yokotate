package com.kyofoundation.yokotate.modules.accounts.repository;

import com.kyofoundation.yokotate.modules.accounts.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CategoryRepository extends JpaRepository<Category, UUID> {

    @Query("""
            SELECT c FROM Category c
            WHERE (c.system = true OR c.tenantId = :tenantId)
            ORDER BY c.system DESC, c.name ASC
            """)
    List<Category> findAllAccessibleByTenantId(@Param("tenantId") UUID tenantId);

    @Query("""
            SELECT c FROM Category c
            WHERE c.id = :id AND (c.system = true OR c.tenantId = :tenantId)
            """)
    Optional<Category> findAccessibleByIdAndTenantId(@Param("id") UUID id, @Param("tenantId") UUID tenantId);

    Optional<Category> findByIdAndTenantId(UUID id, UUID tenantId);

    @Query("""
            SELECT COUNT(c) > 0 FROM Category c
            WHERE LOWER(c.name) = LOWER(:name)
              AND (c.system = true OR c.tenantId = :tenantId)
            """)
    boolean existsAccessibleByNameIgnoreCase(@Param("name") String name, @Param("tenantId") UUID tenantId);
}
