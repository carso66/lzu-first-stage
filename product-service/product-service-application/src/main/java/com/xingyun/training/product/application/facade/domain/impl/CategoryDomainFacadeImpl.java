package com.xingyun.training.product.application.facade.domain.impl;

import com.xingyun.training.product.application.facade.domain.CategoryDomainFacade;
import com.xingyun.training.product.common.enums.product.CommonStatusEnum;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.category.repository.CategoryRepository;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import com.xingyun.training.product.domain.service.CategoryDomainService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Queue;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * <p> @description 类目领域门面实现：处理单聚合仓储拆包、并发锁链成环校验及子孙层级同步。
 *
 * @author : 李松岩
 * @date : 2026-12-17
 **/
@Service
@RequiredArgsConstructor
public class CategoryDomainFacadeImpl implements CategoryDomainFacade {

    private static final long ROOT_PARENT_ID = 0L;
    private static final int ROOT_LEVEL = 1;
    private static final int DEFAULT_SORT = 0;

    private final CategoryRepository categoryRepository;

    /** 新增类目，计算层级并校验同级重名。 */
    @Override
    public Category create(Category category) {
        if (category == null) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
        }
        Long parentId = normalizeParentId(category.getParentId());
        category.setParentId(parentId);
        if (parentId == ROOT_PARENT_ID) {
            category.setLevel(ROOT_LEVEL);
        } else {
            Category parent = getById(parentId);
            CategoryDomainService.assertParentEnabled(parent);
            category.setLevel(resolveLevel(parent) + 1);
        }
        if (category.getSort() == null) {
            category.setSort(DEFAULT_SORT);
        }
        if (category.getStatus() == null) {
            category.setStatus(CommonStatusEnum.ENABLED);
        }
        boolean nameExists = categoryRepository.existsSiblingName(parentId, category.getName(), null);
        CategoryDomainService.assertNameAvailable(nameExists);
        return categoryRepository.save(category);
    }

    /** 根据主键获取类目，缺失时抛出类目不存在异常。 */
    @Override
    public Category getById(Long id) {
        if (id == null) {
            throw new BizException(ProductServiceErrorCode.CATEGORY_NOT_FOUND);
        }
        return categoryRepository.findById(id)
                .orElseThrow(() -> new BizException(ProductServiceErrorCode.CATEGORY_NOT_FOUND));
    }

    /** 局部修改类目，父级变化时通过有序行锁复核父链、防成环并同步调整后代层级。 */
    @Override
    public void update(Long id, Consumer<Category> changes) {
        Category existing = getById(id);
        Category preview = copyCategory(existing);
        if (changes != null) {
            changes.accept(preview);
        }

        boolean parentChanged = !Objects.equals(
                normalizeParentId(existing.getParentId()),
                normalizeParentId(preview.getParentId()));
        boolean nameChanged = !Objects.equals(existing.getName(), preview.getName());
        boolean sortChanged = !Objects.equals(existing.getSort(), preview.getSort());
        boolean statusChanged = !Objects.equals(existing.getStatus(), preview.getStatus());

        Category target = preview;
        int delta = 0;
        List<Category> descendants = List.of();
        if (parentChanged) {
            List<Category> allCategories = categoryRepository.findAllForUpdate();
            Map<Long, Category> categoriesById = buildCategoryMap(allCategories);
            Category lockedExisting = categoriesById.get(id);
            if (lockedExisting == null) {
                throw new BizException(ProductServiceErrorCode.CATEGORY_NOT_FOUND);
            }
            target = copyCategory(lockedExisting);
            target.setParentId(normalizeParentId(preview.getParentId()));
            if (nameChanged) {
                target.setName(preview.getName());
            }
            if (sortChanged) {
                target.setSort(preview.getSort());
            }
            if (statusChanged) {
                target.setStatus(preview.getStatus());
            }

            Long lockedOldParentId = normalizeParentId(lockedExisting.getParentId());
            Long lockedNewParentId = normalizeParentId(target.getParentId());
            if (!Objects.equals(lockedOldParentId, lockedNewParentId)) {
                int newLevel;
                if (lockedNewParentId == ROOT_PARENT_ID) {
                    newLevel = ROOT_LEVEL;
                } else {
                    CategoryDomainService.assertNoCycle(id, lockedNewParentId, categoriesById);
                    Category parent = categoriesById.get(lockedNewParentId);
                    CategoryDomainService.assertParentEnabled(parent);
                    newLevel = resolveLevel(parent) + 1;
                }
                delta = newLevel - resolveLevel(lockedExisting);
                if (delta != 0) {
                    descendants = collectDescendants(id, allCategories);
                }
                target.setLevel(newLevel);
            }
        }

        Long resolvedParentId = normalizeParentId(target.getParentId());
        boolean nameExists = categoryRepository.existsSiblingName(resolvedParentId, target.getName(), id);
        CategoryDomainService.assertNameAvailable(nameExists);

        final Category resolvedTarget = target;
        categoryRepository.update(id, category -> copyMutableFields(resolvedTarget, category));

        if (delta != 0) {
            for (Category descendant : descendants) {
                final int descendantLevel = resolveLevel(descendant) + delta;
                categoryRepository.update(descendant.getId(), child -> child.setLevel(descendantLevel));
            }
        }
    }

    /** 读取全部类目节点。 */
    @Override
    public List<Category> findAll() {
        return categoryRepository.findAll();
    }

    private Long normalizeParentId(Long parentId) {
        return parentId == null ? ROOT_PARENT_ID : parentId;
    }

    private Category copyCategory(Category source) {
        Category copy = new Category();
        copy.setId(source.getId());
        copy.setParentId(source.getParentId());
        copy.setName(source.getName());
        copy.setLevel(source.getLevel());
        copy.setSort(source.getSort());
        copy.setStatus(source.getStatus());
        copy.setCreatedAt(source.getCreatedAt());
        copy.setUpdatedAt(source.getUpdatedAt());
        copy.setVersion(source.getVersion());
        return copy;
    }

    private void copyMutableFields(Category source, Category target) {
        target.setParentId(source.getParentId());
        target.setName(source.getName());
        target.setLevel(source.getLevel());
        target.setSort(source.getSort());
        target.setStatus(source.getStatus());
    }

    private Map<Long, Category> buildCategoryMap(List<Category> categories) {
        if (categories == null || categories.isEmpty()) {
            return Map.of();
        }
        return categories.stream()
                .filter(Objects::nonNull)
                .filter(category -> category.getId() != null)
                .collect(Collectors.toMap(Category::getId, Function.identity(), (left, right) -> left));
    }

    private List<Category> collectDescendants(Long rootId, List<Category> allCategories) {
        Map<Long, List<Category>> childrenByParent = new HashMap<>();
        for (Category category : allCategories) {
            if (category == null || category.getId() == null) {
                continue;
            }
            Long parentId = normalizeParentId(category.getParentId());
            childrenByParent.computeIfAbsent(parentId, key -> new ArrayList<>()).add(category);
        }
        List<Category> descendants = new ArrayList<>();
        Queue<Long> queue = new ArrayDeque<>();
        Set<Long> visited = new HashSet<>();
        visited.add(rootId);
        queue.offer(rootId);
        while (!queue.isEmpty()) {
            Long currentId = queue.poll();
            List<Category> children = childrenByParent.getOrDefault(currentId, List.of());
            for (Category child : children) {
                if (visited.add(child.getId())) {
                    descendants.add(child);
                    queue.offer(child.getId());
                }
            }
        }
        return descendants;
    }

    private int resolveLevel(Category category) {
        return category.getLevel() == null ? ROOT_LEVEL : category.getLevel();
    }
}
