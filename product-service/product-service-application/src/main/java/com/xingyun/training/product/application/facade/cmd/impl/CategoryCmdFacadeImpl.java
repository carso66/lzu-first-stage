package com.xingyun.training.product.application.facade.cmd.impl;

import com.xingyun.training.product.application.converter.CategoryConverter;
import com.xingyun.training.product.application.facade.cmd.CategoryCmdFacade;
import com.xingyun.training.product.application.facade.domain.CategoryDomainFacade;
import com.xingyun.training.product.application.security.SellerRoleGuard;
import com.xingyun.training.product.client.request.CategoryCreateRequest;
import com.xingyun.training.product.client.request.CategoryUpdateRequest;
import com.xingyun.training.product.client.response.CategoryResponse;
import com.xingyun.training.product.common.enums.category.CommonStatus;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import com.xingyun.training.product.domain.service.CategoryDomainService;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.stream.Collectors;

/**
 * 类目写门面实现。
 */
@Service
public class CategoryCmdFacadeImpl implements CategoryCmdFacade {

    private final CategoryDomainFacade categoryDomainFacade;

    public CategoryCmdFacadeImpl(CategoryDomainFacade categoryDomainFacade) {
        this.categoryDomainFacade = categoryDomainFacade;
    }

    @Override
    public CategoryResponse create(CategoryCreateRequest request) {
        SellerRoleGuard.assertSeller();
        Category category = new Category();
        category.setParentId(request.getParentId());
        category.setName(request.getName() == null ? null : request.getName().trim());
        category.setSort(request.getSort() == null ? 0 : request.getSort());
        category.setStatus(request.getStatus() == null ? CommonStatus.ENABLED : CommonStatus.from(request.getStatus()));
        return CategoryConverter.INSTANCE.toResponse(categoryDomainFacade.create(category));
    }

    @Override
    public CategoryResponse update(Long id, CategoryUpdateRequest request) {
        SellerRoleGuard.assertSeller();
        Category existing = categoryDomainFacade.getById(id);

        // null = 保留现有字段（局部更新语义）
        Long newParentId = request.getParentId() == null ? existing.getParentId() : request.getParentId();
        String newName = resolveName(request.getName(), existing.getName());
        Integer newSort = request.getSort() == null ? existing.getSort() : request.getSort();
        CommonStatus newStatus = request.getStatus() == null ? existing.getStatus() : CommonStatus.from(request.getStatus());

        // 防环：findAll 一次性构建 nodeMap 后上溯校验
        Map<Long, Category> nodeMap = categoryDomainFacade.findAll().stream()
                .collect(Collectors.toMap(Category::getId, c -> c));
        CategoryDomainService.checkNoCycle(id, newParentId, nodeMap);

        // 同级重名：定向查询（排除自身）
        if (categoryDomainFacade.existsSiblingName(newParentId, newName, id)) {
            throw new BizException(ProductServiceErrorCode.CATEGORY_NAME_EXISTS);
        }

        // level 随父节点变化
        int newLevel = newParentId == 0L ? 1 : nodeMap.get(newParentId).getLevel() + 1;

        final Long finalParentId = newParentId;
        final String finalName = newName;
        final Integer finalSort = newSort;
        final CommonStatus finalStatus = newStatus;
        final int finalLevel = newLevel;
        categoryDomainFacade.update(id, c -> {
            c.setParentId(finalParentId);
            c.setName(finalName);
            c.setSort(finalSort);
            c.setStatus(finalStatus);
            c.setLevel(finalLevel);
        });

        return CategoryConverter.INSTANCE.toResponse(categoryDomainFacade.getById(id));
    }

    private String resolveName(String name, String existingName) {
        if (name == null) {
            return existingName;
        }
        String trimmed = name.trim();
        if (trimmed.isEmpty()) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
        }
        return trimmed;
    }
}
