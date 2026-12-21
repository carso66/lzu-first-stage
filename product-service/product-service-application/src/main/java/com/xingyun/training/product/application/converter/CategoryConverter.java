package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.client.response.CategoryResponse;
import com.xingyun.training.product.domain.model.category.Category;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

@Mapper
public interface CategoryConverter {
    CategoryConverter INSTANCE = Mappers.getMapper(CategoryConverter.class);

    @Mapping(target = "status", source = "status.code")
    @Mapping(target = "children", ignore = true)
    CategoryResponse toResponse(Category category);
}
