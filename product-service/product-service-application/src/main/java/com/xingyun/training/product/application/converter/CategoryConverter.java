package com.xingyun.training.product.application.converter;

import com.xingyun.training.product.client.response.CategoryResponse;
import com.xingyun.training.product.domain.model.category.Category;

/**
 * <p> @description 类目 Domain -> Response 转换器（静态 INSTANCE，不交给 Spring）。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public final class CategoryConverter {

    /** 静态转换器实例。 */
    public static final CategoryConverter INSTANCE = new CategoryConverter();

    private CategoryConverter() {
    }

    /** 将类目聚合转换为响应对象；children 由树查询单独组装。 */
    public CategoryResponse toResponse(Category category) {
        if (category == null) {
            return null;
        }
        CategoryResponse response = new CategoryResponse();
        response.setId(category.getId());
        response.setParentId(category.getParentId());
        response.setName(category.getName());
        response.setLevel(category.getLevel());
        response.setSort(category.getSort());
        response.setStatus(category.getStatus() == null ? null : category.getStatus().getCode());
        return response;
    }
}