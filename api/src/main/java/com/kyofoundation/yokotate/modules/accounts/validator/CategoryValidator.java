package com.kyofoundation.yokotate.modules.accounts.validator;

import com.kyofoundation.yokotate.common.exception.BadRequestException;
import com.kyofoundation.yokotate.common.exception.ConflictException;
import com.kyofoundation.yokotate.common.exception.ForbiddenException;
import com.kyofoundation.yokotate.modules.accounts.dto.request.UpdateCategoryRequest;
import com.kyofoundation.yokotate.modules.accounts.entity.Category;
import com.kyofoundation.yokotate.modules.accounts.repository.CategoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Valida imutabilidade de categorias padrão do sistema e unicidade por tenant.
 */
@Component
@RequiredArgsConstructor
public class CategoryValidator {

    private final CategoryRepository categoryRepository;

    public void validateCreation(String rawName, UUID tenantId) {
        if (rawName == null || rawName.isBlank()) {
            throw new BadRequestException("O nome da categoria é obrigatório.");
        }
        if (categoryRepository.existsAccessibleByNameIgnoreCase(rawName.trim(), tenantId)) {
            throw new ConflictException("Já existe uma categoria com este nome.");
        }
    }

    public void validateMutableCustomCategory(Category category, UUID tenantId) {
        if (category.isSystem() || !tenantId.equals(category.getTenantId())) {
            throw new ForbiddenException("Categorias padrão do sistema são imutáveis.");
        }
    }

    public void validateUpdate(Category existing, UpdateCategoryRequest request, UUID tenantId) {
        validateMutableCustomCategory(existing, tenantId);
        if (request.name() != null) {
            if (request.name().isBlank()) {
                throw new BadRequestException("O nome da categoria não pode estar em branco.");
            }
            String trimmed = request.name().trim();
            if (!trimmed.equalsIgnoreCase(existing.getName())
                    && categoryRepository.existsAccessibleByNameIgnoreCase(trimmed, tenantId)) {
                throw new ConflictException("Já existe uma categoria com este nome.");
            }
        }
    }
}
