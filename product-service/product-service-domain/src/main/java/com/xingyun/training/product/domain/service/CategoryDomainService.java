package com.xingyun.training.product.domain.service;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.domain.model.category.Category;
import com.xingyun.training.product.domain.repository.CategoryRepository;

import java.util.HashSet;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class CategoryDomainService {
    private final CategoryRepository categories;

    public CategoryDomainService(CategoryRepository categories) {
        this.categories = categories;
    }

    public Category create(Category category) {
        Long parentId = normalizeParent(category.getParentId());
        category.setParentId(parentId);
        Category parent = parentId == 0 ? null : requireEnabled(parentId);
        checkName(parentId, category.getName(), null);
        category.setLevel(parent == null ? 1 : parent.getLevel() + 1);
        category.setStatus(category.getStatus() == null ? CommonStatus.ENABLED : category.getStatus());
        return categories.save(category);
    }

    public Category update(Long id, Category request) {
        Category current = categories.findById(id)
                .orElseThrow(() -> new BizException(ErrorCode.CATEGORY_NOT_FOUND));
        Long parentId = request.getParentId() == null ? current.getParentId() : normalizeParent(request.getParentId());
        checkCycle(id, parentId);
        Category parent = parentId == 0 ? null : requireEnabled(parentId);
        String name = request.getName() == null ? current.getName() : request.getName();
        checkName(parentId, name, id);
        current.setParentId(parentId);
        current.setName(name);
        current.setSort(request.getSort() == null ? current.getSort() : request.getSort());
        current.setStatus(request.getStatus() == null ? current.getStatus() : request.getStatus());
        current.setLevel(parent == null ? 1 : parent.getLevel() + 1);
        categories.update(current);
        refreshDescendantLevels(current);
        return current;
    }

    public Category requireEnabled(Long id) {
        Category category = categories.findById(id)
                .orElseThrow(() -> new BizException(ErrorCode.CATEGORY_NOT_FOUND));
        if (category.getStatus() != CommonStatus.ENABLED) {
            throw new BizException(ErrorCode.CATEGORY_DISABLED);
        }
        return category;
    }

    private void checkName(Long parentId, String name, Long excludeId) {
        if (categories.existsSiblingName(parentId, name, excludeId)) {
            throw new BizException(ErrorCode.CATEGORY_NAME_EXISTS);
        }
    }

    private void checkCycle(Long id, Long newParentId) {
        if (newParentId == 0) {
            return;
        }
        Set<Long> visited = new HashSet<>();
        Long cursor = newParentId;
        while (cursor != null && cursor != 0) {
            if (cursor.equals(id) || !visited.add(cursor)) {
                throw new BizException(ErrorCode.CATEGORY_CYCLE);
            }
            Category current = categories.findById(cursor)
                    .orElseThrow(() -> new BizException(ErrorCode.CATEGORY_NOT_FOUND));
            cursor = current.getParentId();
        }
    }

    private Long normalizeParent(Long parentId) {
        return parentId == null ? 0L : parentId;
    }

    private void refreshDescendantLevels(Category root) {
        Map<Long, List<Category>> children = new HashMap<>();
        for (Category category : categories.findAll()) {
            children.computeIfAbsent(category.getParentId(), ignored -> new ArrayList<>()).add(category);
        }
        ArrayDeque<Category> pending = new ArrayDeque<>();
        pending.add(root);
        while (!pending.isEmpty()) {
            Category parent = pending.remove();
            for (Category child : children.getOrDefault(parent.getId(), List.of())) {
                child.setLevel(parent.getLevel() + 1);
                categories.update(child);
                pending.add(child);
            }
        }
    }
}
