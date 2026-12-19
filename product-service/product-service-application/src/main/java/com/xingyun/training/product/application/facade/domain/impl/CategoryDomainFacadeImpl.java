package com.xingyun.training.product.application.facade.domain.impl;

import com.xingyun.training.product.application.facade.domain.CategoryDomainFacade;
import com.xingyun.training.product.common.domain.constants.CategoryConstants;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.domain.model.category.Category;
import com.xingyun.training.product.domain.repository.CategoryRepository;
import com.xingyun.training.product.domain.service.CategoryDomainService;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * <p> @description 类目领域门面实现。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Service
public class CategoryDomainFacadeImpl implements CategoryDomainFacade {

    private final CategoryRepository categoryRepository;

    public CategoryDomainFacadeImpl(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    /** 创建类目。 */
    @Override
    public Category create(String name, Long parentId, Integer sort) {
        Category parent = (parentId == null || parentId == 0L) ? null : getById(parentId);
        Category category = CategoryDomainService.create(name, parent, sort);
        if (categoryRepository.existsSiblingName(category.getParentId(), category.getName(), null)) {
            throw new BizException(ProductServiceErrorCode.CATEGORY_NAME_EXISTS);
        }
        return categoryRepository.save(category);
    }

    /** 局部更新类目，支持改父级并重算层级、防成环，仅写变化字段。 */
    @Override
    public Category update(Long id, Long parentId, String name, Integer sort, CommonStatus status) {
        Category existing = getById(id);
        Long oldParentId = existing.getParentId();
        String oldName = existing.getName();
        Integer oldSort = existing.getSort();
        CommonStatus oldStatus = existing.getStatus();
        Integer oldLevel = existing.getLevel() == null ? CategoryConstants.ROOT_LEVEL : existing.getLevel();

        Long newParentId = parentId != null ? parentId : oldParentId;
        boolean parentChanged = !Objects.equals(newParentId, oldParentId);
        int newLevel = oldLevel;

        if (parentChanged) {
            if (newParentId == null || newParentId == 0L) {
                newLevel = CategoryConstants.ROOT_LEVEL;
                existing.setParentId(CategoryConstants.ROOT_PARENT_ID);
            } else {
                List<Category> all = categoryRepository.findAll();
                Map<Long, Category> categoriesById = all.stream()
                        .collect(Collectors.toMap(Category::getId, Function.identity(), (a, b) -> a));
                Category parent = categoriesById.get(newParentId);
                if (parent == null) {
                    throw new BizException(ProductServiceErrorCode.CATEGORY_NOT_FOUND);
                }
                if (parent.getStatus() != CommonStatus.ENABLED) {
                    throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
                }
                CategoryDomainService.assertNoCycle(id, newParentId, categoriesById);
                newLevel = parent.getLevel() + 1;
                existing.setParentId(newParentId);
            }
        }

        CategoryDomainService.updateBasicInfo(existing, name, sort, status);
        if (status == CommonStatus.DISABLED && oldStatus != CommonStatus.DISABLED
                && categoryRepository.existsByParentId(id)) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
        }

        if (categoryRepository.existsSiblingName(existing.getParentId(), existing.getName(), id)) {
            throw new BizException(ProductServiceErrorCode.CATEGORY_NAME_EXISTS);
        }

        Set<String> changedFields = new HashSet<>();
        if (!Objects.equals(oldName, existing.getName())) {
            changedFields.add("name");
        }
        if (!Objects.equals(oldSort, existing.getSort())) {
            changedFields.add("sort");
        }
        if (oldStatus != existing.getStatus()) {
            changedFields.add("status");
        }
        if (parentChanged) {
            changedFields.add("parentId");
            existing.setLevel(newLevel);
            if (!Objects.equals(oldLevel, newLevel)) {
                changedFields.add("level");
            }
        }
        if (!changedFields.isEmpty()) {
            categoryRepository.update(existing, changedFields);
        }

        if (parentChanged) {
            int delta = newLevel - oldLevel;
            if (delta != 0) {
                adjustDescendantLevels(id, delta);
            }
        }
        return getById(id);
    }

    /** 按 id 查询，缺失抛类目不存在。 */
    @Override
    public Category getById(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new BizException(ProductServiceErrorCode.CATEGORY_NOT_FOUND));
    }

    /** 查询全部类目。 */
    @Override
    public List<Category> findAll() {
        return categoryRepository.findAll();
    }

    /** 将 id 的全部后代层级平移 delta，仅更新 level 与 updatedAt。 */
    private void adjustDescendantLevels(Long id, int delta) {
        List<Category> all = categoryRepository.findAll();
        Map<Long, Category> byId = all.stream()
                .collect(Collectors.toMap(Category::getId, Function.identity(), (a, b) -> a));
        for (Category node : all) {
            if (Objects.equals(node.getId(), id)) {
                continue;
            }
            if (isDescendantOf(node, id, byId) && node.getLevel() != null) {
                node.setLevel(node.getLevel() + delta);
                categoryRepository.update(node, Set.of("level"));
            }
        }
    }

    /** 判断 node 是否为 ancestorId 的后代（沿父链上溯，带 visited 防环）。 */
    private boolean isDescendantOf(Category node, Long ancestorId, Map<Long, Category> byId) {
        Set<Long> visited = new HashSet<>();
        Long current = node.getParentId();
        while (current != null && current != 0L) {
            if (Objects.equals(current, ancestorId)) {
                return true;
            }
            if (!visited.add(current)) {
                return false;
            }
            Category parent = byId.get(current);
            if (parent == null) {
                return false;
            }
            current = parent.getParentId();
        }
        return false;
    }
}
