package com.xingyun.training.product.application.facade.cmd.impl;

import com.xingyun.training.product.application.converter.CategoryConverter;
import com.xingyun.training.product.application.facade.cmd.CategoryCmdFacade;
import com.xingyun.training.product.application.facade.domain.CategoryDomainFacade;
import com.xingyun.training.product.client.domain.request.category.CategoryCreateRequest;
import com.xingyun.training.product.client.domain.request.category.CategoryUpdateRequest;
import com.xingyun.training.product.client.domain.response.category.CategoryResponse;
import com.xingyun.training.product.common.enums.product.CommonStatusEnum;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * <p> @description 类目写操作门面实现。
 *
 * @author : 李松岩
 * @date : 2026-12-17
 **/
@Service
@RequiredArgsConstructor
public class CategoryCmdFacadeImpl implements CategoryCmdFacade {

    private final CategoryDomainFacade categoryDomainFacade;

    /** 新增类目。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public CategoryResponse createCategory(CategoryCreateRequest request) {
        if (request == null || request.getName() == null || request.getName().isBlank()) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
        }
        Category category = new Category();
        category.setParentId(request.getParentId());
        category.setName(request.getName().trim());
        category.setSort(request.getSort());
        category.setStatus(request.getStatus() == null
                ? CommonStatusEnum.ENABLED
                : CommonStatusEnum.from(request.getStatus()));
        Category saved = categoryDomainFacade.create(category);
        return CategoryConverter.INSTANCE.toResponse(saved);
    }

    /** 修改类目，同事务更新目标节点及受影响后代层级。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public CategoryResponse updateCategory(Long id, CategoryUpdateRequest request) {
        if (request == null) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
        }
        if (request.getName() != null && request.getName().isBlank()) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
        }
        CommonStatusEnum statusEnum = request.getStatus() == null
                ? null
                : CommonStatusEnum.from(request.getStatus());
        categoryDomainFacade.update(id, category -> {
            if (request.getParentId() != null) {
                category.setParentId(request.getParentId());
            }
            if (request.getName() != null) {
                category.setName(request.getName().trim());
            }
            if (request.getSort() != null) {
                category.setSort(request.getSort());
            }
            if (statusEnum != null) {
                category.setStatus(statusEnum);
            }
        });
        return CategoryConverter.INSTANCE.toResponse(categoryDomainFacade.getById(id));
    }
}
