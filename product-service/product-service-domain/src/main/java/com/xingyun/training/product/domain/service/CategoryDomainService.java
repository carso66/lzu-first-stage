package com.xingyun.training.product.domain.service;

import com.xingyun.training.product.common.enums.category.CommonStatusEnum;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.category.root.Category;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Function;

/**
 * <p> @description 类目领域规则：无状态静态方法，不注入 Repository，数据由调用方传入（§四.1）。
 * <p> 第 9 步补齐规则体：同级重名 4002、父级不存在/禁用 4001、成环 4003。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public final class CategoryDomainService {

    /** 顶级类目层级 */
    private static final int TOP_LEVEL = 1;
    /** 顶级类目的父 id（0 表示已到树根） */
    private static final long ROOT_PARENT_ID = 0L;
    /** 父链最大追溯深度，防止脏数据死循环 */
    private static final int MAX_DEPTH = 1000;

    private CategoryDomainService() {
    }

    /**
     * 同级重名校验：已存在同名抛 CATEGORY_NAME_EXISTS。
     */
    public static void checkSiblingName(boolean siblingExists) {
        if (siblingExists) {
            throw new BizException(ProductServiceErrorCode.CATEGORY_NAME_EXISTS);
        }
    }

    /**
     * 父类目校验：父类目不存在或未启用，统一抛 CATEGORY_NOT_FOUND（4001）。
     * <p> 只在「有父类目」（parentId 非 0）时调用；顶级层级由 {@link #calculateLevel(Category)} 给出。
     */
    public static void checkParent(Category parent) {
        if (parent == null || parent.getStatus() == null
                || parent.getStatus() != CommonStatusEnum.ENABLED.getCode()) {
            throw new BizException(ProductServiceErrorCode.CATEGORY_NOT_FOUND);
        }
    }

    /**
     * 计算层级：顶级为 1，子级为父级 + 1。
     */
    public static Integer calculateLevel(Category parent) {
        if (parent == null) {
            return TOP_LEVEL;
        }
        Integer parentLevel = parent.getLevel();
        return (parentLevel == null ? TOP_LEVEL : parentLevel) + 1;
    }

    /**
     * 改父级防成环：沿 newParentId 向上追溯，遇到自身或重复节点即抛 CATEGORY_CYCLE。
     *
     * @param categoryId   被修改的类目 id
     * @param newParentId  目标父类目 id，0 表示升为顶级
     * @param parentLoader 按 id 取父类目的加载器，缺失返回 null
     */
    public static void checkNoCycle(Long categoryId, Long newParentId, Function<Long, Category> parentLoader) {
        if (categoryId == null || newParentId == null || newParentId == ROOT_PARENT_ID) {
            return;
        }
        Set<Long> visited = new HashSet<>();
        Long currentId = newParentId;
        int depth = 0;
        while (currentId != null && currentId != ROOT_PARENT_ID) {
            // 目标父级就是自己（自指），或向上追溯回到走过的节点（脏数据里已存在环）
            if (currentId.equals(categoryId) || !visited.add(currentId)) {
                throw new BizException(ProductServiceErrorCode.CATEGORY_CYCLE);
            }
            if (++depth > MAX_DEPTH) {
                throw new BizException(ProductServiceErrorCode.CATEGORY_CYCLE);
            }
            Category node = parentLoader == null ? null : parentLoader.apply(currentId);
            currentId = node == null ? null : node.getParentId();
        }
    }
}
