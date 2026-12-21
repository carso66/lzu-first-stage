package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.client.domain.response.category.CategoryResponse;
import com.xingyun.training.product.common.enums.product.CommonStatusEnum;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

/**
 * <p> @description 类目领域对象与契约响应转换器。
 *
 * @author : 李松岩
 * @date : 2026-12-17
 **/
@Mapper(builder = @Builder(disableBuilder = true))
public interface CategoryConverter {

    /** 静态转换器实例。 */
    CategoryConverter INSTANCE = Mappers.getMapper(CategoryConverter.class);

    /** 将类目聚合转换为响应对象。 */
    @Mapping(target = "children", ignore = true)
    CategoryResponse toResponse(Category category);

    /** 映射启停枚举为状态码。 */
    default Integer mapStatus(CommonStatusEnum status) {
        return status == null ? null : status.getCode();
    }
}
