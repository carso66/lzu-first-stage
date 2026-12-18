package com.xingyun.training.product.application.facade.query;

import com.xingyun.training.product.client.domain.response.category.CategoryResponse;

import java.util.List;

/**
 * <p> @description 类目读操作门面。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
public interface CategoryQueryFacade {

    /** 查询类目树。 */
    List<CategoryResponse> categoryTree();
}
