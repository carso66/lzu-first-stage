package com.xingyun.training.product.domain.service;

import com.xingyun.training.product.domain.aggregate.category.root.Category;

import java.util.function.Function;

/**
 * <p> @description 类目领域规则：无状态静态方法，不注入 Repository，数据由调用方传入（§四.1）。
 * <p> 本步（第 4 步）只定义签名，方法体在第 9 步实现。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public final class CategoryDomainService {

    /** 父链最大追溯深度，防止脏数据死循环 */
    private static final int MAX_DEPTH = 1000;

    private CategoryDomainService() {
    }

    /**
     * 同级重名校验：已存在同名抛 CATEGORY_NAME_EXISTS。
     */
    public static void checkSiblingName(boolean siblingExists) {
        throw new UnsupportedOperationException("TODO: 第 9 步实现");
    }

    /**
     * 父类目校验：父类目不存在或未启用，统一抛 CATEGORY_NOT_FOUND（4001）。
     */
    public static void checkParent(Category parent) {
        throw new UnsupportedOperationException("TODO: 第 9 步实现");
    }

    /**
     * 计算层级：顶级为 1，子级为父级 + 1。
     */
    public static Integer calculateLevel(Category parent) {
        throw new UnsupportedOperationException("TODO: 第 9 步实现");
    }

    /**
     * 改父级防成环：沿 newParentId 向上追溯，遇到自身或重复节点即抛 CATEGORY_CYCLE。
     *
     * @param categoryId   被修改的类目 id
     * @param newParentId  目标父类目 id，0 表示升为顶级
     * @param parentLoader 按 id 取父类目的加载器，缺失返回 null
     */
    public static void checkNoCycle(Long categoryId, Long newParentId, Function<Long, Category> parentLoader) {
        throw new UnsupportedOperationException("TODO: 第 9 步实现");
    }
}
