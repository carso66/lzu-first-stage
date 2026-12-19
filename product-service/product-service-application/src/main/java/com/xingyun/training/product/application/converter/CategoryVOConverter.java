package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.application.domain.response.category.CategoryVO;
import com.xingyun.training.product.client.response.CategoryResponse;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * 类目 client Response -> HTTP ResponseVO 转换器（MapStruct 静态 INSTANCE，含树 children）。
 */
@Mapper(builder = @Builder(disableBuilder = true))
public interface CategoryVOConverter {

    CategoryVOConverter INSTANCE = Mappers.getMapper(CategoryVOConverter.class);

    CategoryVO toVO(CategoryResponse response);

    List<CategoryVO> toVOList(List<CategoryResponse> responses);
}
