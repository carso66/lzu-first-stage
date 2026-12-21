package com.xingyun.training.product.domain.service;

import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.common.domain.constants.CategoryConstants;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.domain.model.category.Category;

import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * <p> @description 类目领域服务：创建、状态校验、局部修改与父类目防成环。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public final class CategoryDomainService {

    private CategoryDomainService() {
    }

    /**
     * 创建类目：parent 为空表示顶级；否则父级必须启用，层级 = 父级 + 1。
     */
    public static Category create(String name, Category parent, Integer sort) {
        if (name == null || name.isBlank()) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
        }
        Category category = new Category();
        category.setName(name.trim());
        if (parent == null) {
            category.setParentId(CategoryConstants.ROOT_PARENT_ID);
            category.setLevel(CategoryConstants.ROOT_LEVEL);
        } else {
            assertEnabled(parent);
            category.setParentId(parent.getId());
            category.setLevel(parent.getLevel() + 1);
        }
        category.setSort(sort == null ? CategoryConstants.DEFAULT_SORT : sort);
        category.setStatus(CommonStatus.ENABLED);
        return category;
    }

    /** 校验类目存在且处于启用状态。 */
    public static void assertEnabled(Category category) {
        if (category == null) {
            throw new BizException(ProductServiceErrorCode.CATEGORY_NOT_FOUND);
        }
        if (category.getStatus() != CommonStatus.ENABLED) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
        }
    }

    /**
     * 局部更新类目基础信息：参数为 null 表示保留原值；名称为空白字符串视为非法。
     */
    public static void updateBasicInfo(Category category, String name, Integer sort, CommonStatus status) {
        if (category == null) {
            throw new BizException(ProductServiceErrorCode.CATEGORY_NOT_FOUND);
        }
        if (name != null && name.isBlank()) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
        }
        if (name != null) {
            category.setName(name.trim());
        }
        if (sort != null) {
            category.setSort(sort);
        }
        if (status != null) {
            category.setStatus(status);
        }
    }

    /**
     * 校验把 categoryId 的父类目改为 newParentId 时是否成环。
     * 从新父级沿 parentId 向上追溯，遇到自身、重复经过的节点或已存在的环即拒绝。
     */
    public static void assertNoCycle(Long categoryId, Long newParentId, Map<Long, Category> categories) {
        if (categoryId == null || newParentId == null || categories == null) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
        }
        if (Objects.equals(newParentId, CategoryConstants.ROOT_PARENT_ID)) {
            return;
        }
        Set<Long> visited = new HashSet<>();
        Long currentId = newParentId;
        while (!Objects.equals(currentId, CategoryConstants.ROOT_PARENT_ID)) {
            if (Objects.equals(currentId, categoryId)) {
                throw new BizException(ProductServiceErrorCode.CATEGORY_CYCLE);
            }
            if (!visited.add(currentId)) {
                throw new BizException(ProductServiceErrorCode.CATEGORY_CYCLE);
            }
            Category current = categories.get(currentId);
            if (current == null) {
                throw new BizException(ProductServiceErrorCode.CATEGORY_NOT_FOUND);
            }
            Long parentId = current.getParentId();
            if (parentId == null) {
                throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
            }
            currentId = parentId;
        }
    }
}
