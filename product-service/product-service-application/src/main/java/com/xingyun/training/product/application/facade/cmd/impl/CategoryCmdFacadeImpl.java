package com.xingyun.training.product.application.facade.cmd.impl;

import com.xingyun.training.product.application.facade.cmd.CategoryCmdFacade;
import com.xingyun.training.product.client.domain.request.category.CategoryCreateRequest;
import com.xingyun.training.product.client.domain.request.category.CategoryUpdateRequest;
import com.xingyun.training.product.client.domain.response.category.CategoryResponse;
import org.springframework.stereotype.Service;

/**
 * <p> @description 类目写操作占位门面。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
@Service
public class CategoryCmdFacadeImpl implements CategoryCmdFacade {

    /** 新增类目。 */
    @Override
    public CategoryResponse createCategory(CategoryCreateRequest request) {
        throw new UnsupportedOperationException("待 S2 评审后实现新增类目");
    }

    /** 修改类目。 */
    @Override
    public CategoryResponse updateCategory(Long id, CategoryUpdateRequest request) {
        throw new UnsupportedOperationException("待 S2 评审后实现修改类目");
    }
}
