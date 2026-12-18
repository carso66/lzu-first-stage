package com.xingyun.training.product.domain.service;

import com.xingyun.training.product.common.enums.product.CommonStatusEnum;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.category.root.Category;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * <p> @description 类目的父级、命名及树结构规则。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
public final class CategoryDomainService {

    private static final long ROOT_PARENT_ID = 0L;

    private CategoryDomainService() {
    }

    /** 校验指定的父类目处于启用状态。 */
    public static void assertParentEnabled(Category parent) {
        if (parent == null || parent.getStatus() != CommonStatusEnum.ENABLED) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
        }
    }

    /** 校验同一父级下没有其他类目使用该名称。 */
    public static void assertNameAvailable(boolean nameExists) {
        if (nameExists) {
            throw new BizException(ProductServiceErrorCode.CATEGORY_NAME_EXISTS);
        }
    }

    /** 基于已有类目校验目标父链不会形成环，顶级父 ID 为 0。 */
    public static void assertNoCycle(Long categoryId, Long parentId, Map<Long, Category> categoriesById) {
        if (parentId == null) {
            throw new BizException(ProductServiceErrorCode.PARAM_ERROR);
        }
        if (parentId == ROOT_PARENT_ID) {
            return;
        }
        if (categoryId != null && categoryId.equals(parentId)) {
            throw new BizException(ProductServiceErrorCode.CATEGORY_CYCLE);
        }
        if (categoriesById == null) {
            throw new BizException(ProductServiceErrorCode.CATEGORY_NOT_FOUND);
        }

        Set<Long> visited = new HashSet<>();
        Long currentId = parentId;
        while (currentId != ROOT_PARENT_ID) {
            if (categoryId != null && categoryId.equals(currentId)) {
                throw new BizException(ProductServiceErrorCode.CATEGORY_CYCLE);
            }
            if (!visited.add(currentId)) {
                throw new BizException(ProductServiceErrorCode.CATEGORY_CYCLE);
            }
            Category current = categoriesById.get(currentId);
            if (current == null || current.getParentId() == null) {
                throw new BizException(ProductServiceErrorCode.CATEGORY_NOT_FOUND);
            }
            currentId = current.getParentId();
        }
    }
}
