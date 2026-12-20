package com.xingyun.training.product.application.facade.cmd;

import com.xingyun.training.product.client.request.CategoryCreateRequest;
import com.xingyun.training.product.client.request.CategoryUpdateRequest;
import com.xingyun.training.product.client.response.CategoryResponse;

/**
 * 类目写操作接口
 */
public interface CategoryCmdFacade {

    /** 创建类目，返回已经保存的类目信息 */
    CategoryResponse create(CategoryCreateRequest request);

    /** 卖家局部修改类目；移动时在同一事务内同步全部子孙层级。 */
    CategoryResponse update(Long id, CategoryUpdateRequest request);
}
