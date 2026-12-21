package com.xingyun.training.product.application.facade.query;

import com.xingyun.training.product.client.response.CategoryResponse;

import java.util.List;

/**
 * 类目查询门面。
 */
public interface CategoryQueryFacade {

    /** 查询类目树 */
    List<CategoryResponse> categoryTree();
}