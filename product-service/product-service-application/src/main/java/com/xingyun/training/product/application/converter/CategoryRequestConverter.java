package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.application.domain.request.category.CategoryCreateRequestVO;
import com.xingyun.training.product.application.domain.request.category.CategoryUpdateRequestVO;
import com.xingyun.training.product.client.domain.request.category.CategoryCreateRequest;
import com.xingyun.training.product.client.domain.request.category.CategoryUpdateRequest;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

/**
 * <p> @description 类目请求转换器。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
@Mapper(builder = @Builder(disableBuilder = true))
public interface CategoryRequestConverter {

    /** 静态转换器实例。 */
    CategoryRequestConverter INSTANCE = Mappers.getMapper(CategoryRequestConverter.class);

    /** 新增类目。 */
    CategoryCreateRequest toRequest(CategoryCreateRequestVO vo);

    /** 修改类目。 */
    CategoryUpdateRequest toRequest(CategoryUpdateRequestVO vo);
}
