package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.application.domain.response.category.CategoryAttributeResponseVO;
import com.xingyun.training.product.application.domain.response.category.CategoryResponseVO;
import com.xingyun.training.product.client.response.CategoryAttributeResponse;
import com.xingyun.training.product.client.response.CategoryResponse;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

/**
 * <p> @description 类目 HTTP 出参转换器：Response -> ResponseVO（树形 children 递归映射）；
 * <p> 只做契约到 HTTP 表示的搬运，不改变字段语义。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Mapper(builder = @Builder(disableBuilder = true))
public interface CategoryVOConverter {

    /** 静态转换器实例。 */
    CategoryVOConverter INSTANCE = Mappers.getMapper(CategoryVOConverter.class);

    /**
     * 类目响应转 VO（children 递归转换）。
     */
    CategoryResponseVO toVO(CategoryResponse response);

    /**
     * 类目属性响应转 VO。
     */
    CategoryAttributeResponseVO toVO(CategoryAttributeResponse response);
}
