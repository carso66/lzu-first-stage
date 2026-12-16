package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.application.domain.response.category.CategoryResponseVO;
import com.xingyun.training.product.client.domain.response.category.CategoryResponse;
import com.xingyun.training.product.common.domain.response.ApiResponse;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

/**
 * <p> @description 类目响应 VO 转换器。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
@Mapper(builder = @Builder(disableBuilder = true))
public interface CategoryVOConverter {

    /** 静态转换器实例。 */
    CategoryVOConverter INSTANCE = Mappers.getMapper(CategoryVOConverter.class);

    /** 新增类目。 */
    ApiResponse<CategoryResponseVO> toResponse(ApiResponse<CategoryResponse> response);

    /** 查询类目树。 */
    ApiResponse<List<CategoryResponseVO>> toListResponse(ApiResponse<List<CategoryResponse>> response);
}
