package com.xingyun.training.product.domain.service;

import com.xingyun.training.product.domain.aggregate.category.root.Category;

import java.util.Map;

/**
 * <p> @description 类目的父级、命名及树结构规则。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
public final class CategoryDomainService {

    private CategoryDomainService() {
    }

    /** 校验指定的父类目处于启用状态。 */
    public static void assertParentEnabled(Category parent) {
        throw new UnsupportedOperationException("待 S2 评审后实现");
    }

    /** 校验同一父级下没有其他类目使用该名称。 */
    public static void assertNameAvailable(boolean nameExists) {
        throw new UnsupportedOperationException("待 S2 评审后实现");
    }

    /** 基于已有类目校验目标父链不会形成环，顶级父 ID 为 0。 */
    public static void assertNoCycle(Long categoryId, Long parentId, Map<Long, Category> categoriesById) {
        throw new UnsupportedOperationException("待 S2 评审后实现");
    }
}
