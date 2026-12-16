package com.xingyun.training.product.application.facade.cmd;

import com.xingyun.training.product.client.domain.request.category.CategoryCreateRequest;
import com.xingyun.training.product.client.domain.request.category.CategoryUpdateRequest;
import com.xingyun.training.product.client.domain.response.category.CategoryResponse;

/**
 * <p> @description 类目写操作门面。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
public interface CategoryCmdFacade {

    /** 新增类目。 */
    CategoryResponse createCategory(CategoryCreateRequest request);

    /** 修改类目。 */
    CategoryResponse updateCategory(Long id, CategoryUpdateRequest request);
}
