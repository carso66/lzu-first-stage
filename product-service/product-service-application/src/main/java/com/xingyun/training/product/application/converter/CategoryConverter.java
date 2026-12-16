package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.client.response.CategoryResponse;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

/**
 * <p> @description 类目出参转换器：Domain -> Response；children 由 QueryFacade 组装，
 * <p> 转换器只负责节点自身字段，避免「转一次就把父子关系冲掉」。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Mapper(builder = @Builder(disableBuilder = true))
public interface CategoryConverter {

    /** 静态转换器实例。 */
    CategoryConverter INSTANCE = Mappers.getMapper(CategoryConverter.class);

    /**
     * 类目聚合转响应对象（不含子节点）。
     */
    @Mapping(target = "children", ignore = true)
    CategoryResponse toResponse(Category category);
}
