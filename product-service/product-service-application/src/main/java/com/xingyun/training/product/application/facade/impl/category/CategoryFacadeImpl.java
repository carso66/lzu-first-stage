package com.xingyun.training.product.application.facade.impl.category;

import com.xingyun.training.product.application.facade.cmd.CategoryCmdFacade;
import com.xingyun.training.product.application.facade.query.CategoryQueryFacade;
import com.xingyun.training.product.client.domain.request.category.CategoryCreateRequest;
import com.xingyun.training.product.client.domain.request.category.CategoryUpdateRequest;
import com.xingyun.training.product.client.domain.response.category.CategoryResponse;
import com.xingyun.training.product.client.facade.CategoryFacade;
import com.xingyun.training.product.common.domain.response.ApiResponse;
import com.xingyun.training.product.common.util.ResponseUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * <p> @description 类目契约实现，委托给读写门面。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
@Service
@RequiredArgsConstructor
public class CategoryFacadeImpl implements CategoryFacade {

    private final CategoryCmdFacade cmdFacade;
    private final CategoryQueryFacade queryFacade;

    /** 新增类目。 */
    @Override
    public ApiResponse<CategoryResponse> createCategory(CategoryCreateRequest request) {
        return ResponseUtil.success(cmdFacade.createCategory(request));
    }

    /** 修改类目。 */
    @Override
    public ApiResponse<CategoryResponse> updateCategory(Long id, CategoryUpdateRequest request) {
        return ResponseUtil.success(cmdFacade.updateCategory(id, request));
    }

    /** 查询类目树。 */
    @Override
    public ApiResponse<List<CategoryResponse>> categoryTree() {
        return ResponseUtil.success(queryFacade.categoryTree());
    }
}
