package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.client.response.CategoryResponse;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import org.mapstruct.AfterMapping;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.factory.Mappers;

/**
 * 类目聚合根 → 类目响应 DTO 转换器。
 */
@Mapper(builder = @Builder(disableBuilder = true))
public interface CategoryConverter {

    CategoryConverter INSTANCE = Mappers.getMapper(CategoryConverter.class);

    /**
     * Category → CategoryResponse。status（CommonStatus→Integer）由 {@link #fillStatus} 填充；
     * children 忽略（由 CategoryQueryFacadeImpl 组装树时挂接）。
     */
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "children", ignore = true)
    CategoryResponse toResponse(Category category);

    @AfterMapping
    default void fillStatus(Category category, @MappingTarget CategoryResponse response) {
        response.setStatus(category.getStatus() == null ? null : category.getStatus().getCode());
    }
}
