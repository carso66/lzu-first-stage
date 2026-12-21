package com.xingyun.training.product.application.facade.cmd;

import com.xingyun.training.product.client.request.CategoryCreateRequest;
import com.xingyun.training.product.client.request.CategoryUpdateRequest;
import com.xingyun.training.product.client.response.CategoryResponse;

/**
 * 类目写操作门面。
 */
public interface CategoryCmdFacade {

    /** 新增类目 */
    CategoryResponse createCategory(CategoryCreateRequest request);

    /** 修改类目 */
    CategoryResponse updateCategory(
            Long id,
            CategoryUpdateRequest request);
}