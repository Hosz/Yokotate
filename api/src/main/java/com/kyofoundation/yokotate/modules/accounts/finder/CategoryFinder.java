package com.kyofoundation.yokotate.modules.accounts.finder;

import com.kyofoundation.yokotate.common.exception.ResourceNotFoundException;
import com.kyofoundation.yokotate.modules.accounts.entity.Category;
import com.kyofoundation.yokotate.modules.accounts.repository.CategoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * Finder dedicado para categorias de sistema e customizadas por tenant.
 */
@Component
@RequiredArgsConstructor
public class CategoryFinder {

    private final CategoryRepository categoryRepository;

    public List<Category> findAllAccessible(UUID tenantId) {
        return categoryRepository.findAllAccessibleByTenantId(tenantId);
    }

    public Category findAccessibleById(UUID categoryId, UUID tenantId) {
        return categoryRepository.findAccessibleByIdAndTenantId(categoryId, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Categoria não encontrada."));
    }

    public Category findEditableById(UUID categoryId, UUID tenantId) {
        return categoryRepository.findAccessibleByIdAndTenantId(categoryId, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Categoria não encontrada."));
    }
}
