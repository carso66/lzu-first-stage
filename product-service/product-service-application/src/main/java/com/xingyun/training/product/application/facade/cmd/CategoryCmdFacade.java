package com.xingyun.training.product.application.facade.cmd;

import com.xingyun.training.product.client.request.CategoryCreateRequest;
import com.xingyun.training.product.client.request.CategoryUpdateRequest;
import com.xingyun.training.product.client.response.CategoryResponse;

/**
 * <p> @description 类目写操作门面。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public interface CategoryCmdFacade {

    /** 新增类目（同级不重名、算 level）。 */
    CategoryResponse create(CategoryCreateRequest request);

    /** 修改类目（改 parentId 须防环）。 */
    CategoryResponse update(Long id, CategoryUpdateRequest request);
}
