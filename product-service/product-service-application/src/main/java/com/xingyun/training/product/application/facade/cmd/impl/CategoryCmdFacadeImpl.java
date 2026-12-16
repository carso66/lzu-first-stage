package com.xingyun.training.product.application.facade.cmd.impl;

import com.xingyun.training.product.application.converter.CategoryConverter;
import com.xingyun.training.product.application.facade.cmd.CategoryCmdFacade;
import com.xingyun.training.product.application.facade.domain.CategoryDomainFacade;
import com.xingyun.training.product.client.request.CategoryCreateRequest;
import com.xingyun.training.product.client.request.CategoryUpdateRequest;
import com.xingyun.training.product.client.response.CategoryResponse;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.domain.model.category.Category;
import org.springframework.stereotype.Service;

/**
 * <p> @description 类目写操作门面实现。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Service
public class CategoryCmdFacadeImpl implements CategoryCmdFacade {

    private final CategoryDomainFacade categoryDomainFacade;

    public CategoryCmdFacadeImpl(CategoryDomainFacade categoryDomainFacade) {
        this.categoryDomainFacade = categoryDomainFacade;
    }

    /** 新增类目。 */
    @Override
    public CategoryResponse create(CategoryCreateRequest request) {
        Category category = categoryDomainFacade.create(request.getName(), request.getParentId(), request.getSort());
        return CategoryConverter.INSTANCE.toResponse(category);
    }

    /** 修改类目。 */
    @Override
    public CategoryResponse update(Long id, CategoryUpdateRequest request) {
        CommonStatus status = request.getStatus() == null ? null : CommonStatus.from(request.getStatus());
        Category category = categoryDomainFacade.update(id, request.getParentId(),
                request.getName(), request.getSort(), status);
        return CategoryConverter.INSTANCE.toResponse(category);
    }
}
