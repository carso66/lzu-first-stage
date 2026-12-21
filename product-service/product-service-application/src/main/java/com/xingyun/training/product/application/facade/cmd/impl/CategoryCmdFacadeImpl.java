package com.xingyun.training.product.application.facade.cmd.impl;

import com.xingyun.training.product.application.ability.UserAbilityProvider;
import com.xingyun.training.product.application.converter.CategoryConverter;
import com.xingyun.training.product.application.facade.cmd.CategoryCmdFacade;
import com.xingyun.training.product.application.facade.domain.CategoryDomainFacade;
import com.xingyun.training.product.client.request.CategoryCreateRequest;
import com.xingyun.training.product.client.request.CategoryUpdateRequest;
import com.xingyun.training.product.client.response.CategoryResponse;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.domain.model.category.Category;
import com.xingyun.training.product.domain.service.CategoryDomainService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;

@Service
public class CategoryCmdFacadeImpl implements CategoryCmdFacade {

    private final CategoryDomainFacade categories;
    private final UserAbilityProvider users;

    public CategoryCmdFacadeImpl(CategoryDomainFacade categories, UserAbilityProvider users) {
        this.categories = categories;
        this.users = users;
    }

    @Override
    @Transactional
    public CategoryResponse createCategory(CategoryCreateRequest request) {
        users.requireEnabledSeller();
        Long parentId = request.getParentId() == null ? 0L : request.getParentId();
        Category parent = getEnabledParent(parentId);
        String name = checkedName(request.getName(), parentId, null);
        Category category = new Category();
        category.setParentId(parentId);
        category.setName(name);
        category.setLevel(CategoryDomainService.calculateLevel(parent));
        category.setSort(request.getSort() == null ? 0 : request.getSort());
        category.setStatus(request.getStatus() == null ? CommonStatus.ENABLED : toStatus(request.getStatus()));
        return CategoryConverter.INSTANCE.toResponse(categories.create(category));
    }

    @Override
    @Transactional
    public CategoryResponse updateCategory(Long id, CategoryUpdateRequest request) {
        users.requireEnabledSeller();
        Category before = categories.getById(id);
        // 未传 parentId 时保留原父级，显式传 0 才移动到顶级。
        Long parentId = request.getParentId() == null ? before.getParentId() : request.getParentId();
        boolean moved = !parentId.equals(before.getParentId());
        List<Category> all = moved ? categories.findAll() : List.of();
        if (moved) {
            CategoryDomainService.assertNoCycle(id, parentId, all);
        }
        int level = moved ? CategoryDomainService.calculateLevel(getEnabledParent(parentId)) : before.getLevel();
        String name = checkedName(request.getName() == null ? before.getName() : request.getName(), parentId, id);
        CommonStatus status = request.getStatus() == null ? before.getStatus() : toStatus(request.getStatus());
        int delta = level - before.getLevel();

        categories.update(id, category -> {
            category.setParentId(parentId);
            category.setLevel(level);
            category.setName(name);
            category.setStatus(status);
            if (request.getSort() != null) {
                category.setSort(request.getSort());
            }
        });
        if (delta != 0) {
            shiftDescendants(id, delta, all);
        }
        return CategoryConverter.INSTANCE.toResponse(categories.getById(id));
    }

    private Category getEnabledParent(Long parentId) {
        if (parentId == 0L) {
            return null;
        }
        Category parent = categories.getById(parentId);
        CategoryDomainService.assertEnabled(parent);
        return parent;
    }

    private String checkedName(String name, Long parentId, Long excludeId) {
        if (name == null || name.isBlank()) {
            throw new BizException(ErrorCode.PARAM_ERROR, "类目名不能为空");
        }
        String trimmed = name.strip();
        CategoryDomainService.assertNameUnique(categories.existsSiblingName(parentId, trimmed, excludeId));
        return trimmed;
    }

    private CommonStatus toStatus(int status) {
        if (status != 0 && status != 1) {
            throw new BizException(ErrorCode.PARAM_ERROR, "类目状态必须是 0 或 1");
        }
        return CommonStatus.from(status);
    }

    /** 复用防环时读到的节点，逐层调整子树。其他分支保持不变。 */
    private void shiftDescendants(Long id, int delta, List<Category> all) {
        Map<Long, List<Category>> children = new HashMap<>();
        for (Category category : all) {
            children.computeIfAbsent(category.getParentId(), key -> new ArrayList<>()).add(category);
        }
        Queue<Long> pending = new ArrayDeque<>();
        pending.add(id);
        while (!pending.isEmpty()) {
            Long parentId = pending.remove();
            for (Category child : children.getOrDefault(parentId, List.of())) {
                if (child.getId().equals(id)) {
                    throw new BizException(ErrorCode.CATEGORY_CYCLE);
                }
                int newLevel = child.getLevel() + delta;
                categories.update(child.getId(), category -> category.setLevel(newLevel));
                pending.add(child.getId());
            }
        }
    }
}
