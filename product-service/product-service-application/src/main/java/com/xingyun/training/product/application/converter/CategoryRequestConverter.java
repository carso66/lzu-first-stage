package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.application.domain.request.category.CategoryCreateRequestVO;
import com.xingyun.training.product.application.domain.request.category.CategoryUpdateRequestVO;
import com.xingyun.training.product.client.request.CategoryCreateRequest;
import com.xingyun.training.product.client.request.CategoryUpdateRequest;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

/**
 * 类目 HTTP RequestVO -> client Request 转换器（MapStruct 静态 INSTANCE）。
 */
@Mapper(builder = @Builder(disableBuilder = true))
public interface CategoryRequestConverter {

    CategoryRequestConverter INSTANCE = Mappers.getMapper(CategoryRequestConverter.class);

    CategoryCreateRequest toRequest(CategoryCreateRequestVO vo);

    CategoryUpdateRequest toRequest(CategoryUpdateRequestVO vo);
}
