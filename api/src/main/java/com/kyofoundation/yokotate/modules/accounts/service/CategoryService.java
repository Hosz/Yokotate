package com.kyofoundation.yokotate.modules.accounts.service;

import com.kyofoundation.yokotate.common.security.TenantContext;
import com.kyofoundation.yokotate.modules.accounts.dto.request.CreateCategoryRequest;
import com.kyofoundation.yokotate.modules.accounts.dto.request.UpdateCategoryRequest;
import com.kyofoundation.yokotate.modules.accounts.dto.response.CategoryResponse;
import com.kyofoundation.yokotate.modules.accounts.entity.Category;
import com.kyofoundation.yokotate.modules.accounts.finder.CategoryFinder;
import com.kyofoundation.yokotate.modules.accounts.mapper.CategoryMapper;
import com.kyofoundation.yokotate.modules.accounts.repository.CategoryRepository;
import com.kyofoundation.yokotate.modules.accounts.validator.CategoryValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Orquestração de categorias padrão do sistema e customizadas por tenant (RF23).
 */
@Service
@RequiredArgsConstructor
public class CategoryService {

    private final TenantContext tenantContext;
    private final CategoryFinder categoryFinder;
    private final CategoryValidator categoryValidator;
    private final CategoryMapper categoryMapper;
    private final CategoryRepository categoryRepository;

    @Transactional(readOnly = true)
    public List<CategoryResponse> listCategories() {
        UUID tenantId = tenantContext.requireCurrentTenantId();
        return categoryFinder.findAllAccessible(tenantId).stream()
                .map(categoryMapper::toResponse)
                .toList();
    }

    @Transactional
    public CategoryResponse createCategory(CreateCategoryRequest request) {
        UUID tenantId = tenantContext.requireCurrentTenantId();
        categoryValidator.validateCreation(request.name(), tenantId);
        Category saved = categoryRepository.save(categoryMapper.toCustomEntity(request, tenantId));
        return categoryMapper.toResponse(saved);
    }

    @Transactional
    public CategoryResponse updateCategory(UUID categoryId, UpdateCategoryRequest request) {
        UUID tenantId = tenantContext.requireCurrentTenantId();
        Category existing = categoryFinder.findEditableById(categoryId, tenantId);
        categoryValidator.validateUpdate(existing, request, tenantId);
        categoryMapper.applyUpdate(existing, request);
        return categoryMapper.toResponse(categoryRepository.save(existing));
    }

    @Transactional
    public void deleteCategory(UUID categoryId) {
        UUID tenantId = tenantContext.requireCurrentTenantId();
        Category existing = categoryFinder.findEditableById(categoryId, tenantId);
        categoryValidator.validateMutableCustomCategory(existing, tenantId);
        categoryRepository.delete(existing);
    }
}
