package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.client.response.CategoryResponse;
import com.xingyun.training.product.domain.model.category.Category;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

/**
 * 类目 Domain -> Response 转换器（MapStruct 静态 INSTANCE）。
 */
@Mapper(builder = @Builder(disableBuilder = true))
public interface CategoryConverter {

    CategoryConverter INSTANCE = Mappers.getMapper(CategoryConverter.class);

    @Mapping(target = "children", ignore = true)
    @Mapping(target = "status", source = "status.code")
    CategoryResponse toResponse(Category category);
}
