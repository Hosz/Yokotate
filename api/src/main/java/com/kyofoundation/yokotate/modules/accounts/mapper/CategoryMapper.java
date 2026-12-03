package com.kyofoundation.yokotate.modules.accounts.mapper;

import com.kyofoundation.yokotate.modules.accounts.dto.request.CreateCategoryRequest;
import com.kyofoundation.yokotate.modules.accounts.dto.request.UpdateCategoryRequest;
import com.kyofoundation.yokotate.modules.accounts.dto.response.CategoryResponse;
import com.kyofoundation.yokotate.modules.accounts.entity.Category;
import com.kyofoundation.yokotate.modules.accounts.enums.UrbanBuildingType;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Mapper dedicado entre entidade Category e DTOs.
 */
@Component
public class CategoryMapper {

    public Category toCustomEntity(CreateCategoryRequest request, UUID tenantId) {
        return Category.builder()
                .tenantId(tenantId)
                .name(request.name().trim())
                .envelopeBucket(request.envelopeBucket())
                .urbanBuildingType(request.urbanBuildingType() != null
                        ? request.urbanBuildingType()
                        : UrbanBuildingType.NONE)
                .system(false)
                .build();
    }

    public void applyUpdate(Category category, UpdateCategoryRequest request) {
        if (request.name() != null) {
            category.setName(request.name().trim());
        }
        if (request.envelopeBucket() != null) {
            category.setEnvelopeBucket(request.envelopeBucket());
        }
        if (request.urbanBuildingType() != null) {
            category.setUrbanBuildingType(request.urbanBuildingType());
        }
    }

    public CategoryResponse toResponse(Category category) {
        return new CategoryResponse(
                category.getId(),
                category.getName(),
                category.getEnvelopeBucket(),
                category.getUrbanBuildingType(),
                category.isSystem()
        );
    }
}
