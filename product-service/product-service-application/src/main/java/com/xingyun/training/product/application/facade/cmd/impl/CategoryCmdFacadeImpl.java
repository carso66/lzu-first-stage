package com.xingyun.training.product.application.facade.cmd.impl;

import com.xingyun.training.product.application.converter.ProductResponseConverter;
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
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/** 处理类目新增、局部修改和移动子树。 */
@Service
@RequiredArgsConstructor
public class CategoryCmdFacadeImpl implements CategoryCmdFacade {
    private static final int DEFAULT_SORT = 0;
    private final CategoryDomainFacade categories;

    /** 填入默认状态和层级后再保存新类目。 */
    @Override
    @Transactional
    public CategoryResponse create(CategoryCreateRequest request) {
        long parentId = request.getParentId() == null
                ? CategoryDomainService.ROOT_PARENT_ID : request.getParentId();
        String name = checkedName(request.getName());
        int level = CategoryDomainService.resolveLevel(parentId, byId(categories.findAll()));
        categories.checkSiblingName(parentId, name, null);

        Category category = new Category();
        category.setParentId(parentId);
        category.setName(name);
        category.setLevel(level);
        category.setSort(request.getSort() == null ? DEFAULT_SORT : request.getSort());
        category.setStatus(request.getStatus() == null ? CommonStatus.ENABLED : CommonStatus.from(request.getStatus()));
        return ProductResponseConverter.INSTANCE.toResponse(categories.save(category));
    }

    /** 改父类目时重新计算整棵子树的层级。 */
    @Override
    @Transactional
    public CategoryResponse update(Long id, CategoryUpdateRequest request) {
        Category current = categories.getById(id);
        Long parentId = request.getParentId() == null ? current.getParentId() : request.getParentId();
        String name = request.getName() == null ? current.getName() : checkedName(request.getName());
        boolean moving = !Objects.equals(parentId, current.getParentId());
        List<Category> snapshot = moving ? categories.findAll() : List.of();
        Integer newLevel = moving ? Integer.valueOf(checkedLevel(id, parentId, snapshot)) : current.getLevel();
        if (moving || request.getName() != null) {
            categories.checkSiblingName(parentId, name, id);
        }
        CommonStatus status = request.getStatus() == null ? null : CommonStatus.from(request.getStatus());
        categories.update(id, edited -> {
            if (moving) {
                edited.setParentId(parentId);
                edited.setLevel(newLevel);
            }
            if (request.getName() != null) {
                edited.setName(name);
            }
            if (request.getSort() != null) {
                edited.setSort(request.getSort());
            }
            if (status != null) {
                edited.setStatus(status);
            }
        });
        if (moving) {
            updateDescendantLevels(id, newLevel, snapshot);
        }
        return ProductResponseConverter.INSTANCE.toResponse(categories.getById(id));
    }

    private int checkedLevel(Long id, Long parentId, List<Category> snapshot) {
        Map<Long, Category> index = byId(snapshot);
        CategoryDomainService.checkNoCycle(id, parentId, index);
        return CategoryDomainService.resolveLevel(parentId, index);
    }

    private Map<Long, Category> byId(List<Category> list) {
        return list.stream().collect(Collectors.toMap(Category::getId, Function.identity()));
    }

    private void updateDescendantLevels(Long id, int level, List<Category> snapshot) {
        Map<Long, List<Category>> children = snapshot.stream().collect(Collectors.groupingBy(Category::getParentId));
        var pending = new ArrayDeque<LevelUpdate>();
        var visited = new HashSet<Long>();
        pending.add(new LevelUpdate(id, level));
        while (!pending.isEmpty()) {
            LevelUpdate parent = pending.remove();
            if (!visited.add(parent.id())) {
                throw new BizException(ErrorCode.CATEGORY_CYCLE);
            }
            int childLevel = parent.level() + 1;
            for (Category child : children.getOrDefault(parent.id(), List.of())) {
                categories.update(child.getId(), edited -> edited.setLevel(childLevel));
                pending.add(new LevelUpdate(child.getId(), childLevel));
            }
        }
    }

    private String checkedName(String name) {
        if (name == null || name.isBlank() || name.strip().length() > 64) {
            throw new BizException(ErrorCode.PARAM_ERROR, "类目名称须为 1 到 64 个字符");
        }
        return name.strip();
    }

    private record LevelUpdate(Long id, int level) { }
}
