package com.xingyun.training.product.application.facade.domain.impl;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.domain.constants.CategoryConstants;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.domain.model.category.Category;
import com.xingyun.training.product.domain.repository.CategoryRepository;
import com.xingyun.training.product.domain.service.CategoryDomainService;
import com.xingyun.training.product.application.facade.domain.CategoryDomainFacade;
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
            throw new BizException(ErrorCode.CATEGORY_NAME_EXISTS);
        }
        return categoryRepository.save(category);
    }

    /** 局部更新类目，支持改父级并重算层级、防成环。 */
    @Override
    public Category update(Long id, Long parentId, String name, Integer sort, CommonStatus status) {
        Category existing = getById(id);
        Long newParentId = parentId != null ? parentId : existing.getParentId();
        boolean parentChanged = !Objects.equals(newParentId, existing.getParentId());
        int newLevel = existing.getLevel() == null ? CategoryConstants.ROOT_LEVEL : existing.getLevel();

        if (parentChanged) {
            if (newParentId == null || newParentId == 0L) {
                newLevel = CategoryConstants.ROOT_LEVEL;
                existing.setParentId(CategoryConstants.ROOT_PARENT_ID);
            } else {
                Category parent = getById(newParentId);
                if (parent.getStatus() != CommonStatus.ENABLED) {
                    throw new BizException(ErrorCode.PARAM_ERROR, "父类目已禁用");
                }
                Map<Long, Category> categoriesById = categoryRepository.findAll().stream()
                        .collect(Collectors.toMap(Category::getId, Function.identity(), (a, b) -> a));
                CategoryDomainService.assertNoCycle(id, newParentId, categoriesById);
                newLevel = parent.getLevel() + 1;
                existing.setParentId(newParentId);
            }
        }

        CategoryDomainService.updateBasicInfo(existing, name, sort, status);

        if (categoryRepository.existsSiblingName(existing.getParentId(), existing.getName(), id)) {
            throw new BizException(ErrorCode.CATEGORY_NAME_EXISTS);
        }

        if (parentChanged) {
            int delta = newLevel - (existing.getLevel() == null ? newLevel : existing.getLevel());
            existing.setLevel(newLevel);
            categoryRepository.update(existing);
            if (delta != 0) {
                adjustDescendantLevels(id, delta);
            }
        } else {
            categoryRepository.update(existing);
        }
        return getById(id);
    }

    /** 按 id 查询，缺失抛类目不存在。 */
    @Override
    public Category getById(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new BizException(ErrorCode.CATEGORY_NOT_FOUND));
    }

    /** 查询全部类目。 */
    @Override
    public List<Category> findAll() {
        return categoryRepository.findAll();
    }

    /** 将 id 的全部后代层级平移 delta。 */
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
                categoryRepository.update(node);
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
