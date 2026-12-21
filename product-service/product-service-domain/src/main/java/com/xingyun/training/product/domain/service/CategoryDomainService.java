package com.xingyun.training.product.domain.service;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.domain.constants.CategoryConstants;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import com.xingyun.training.product.common.model.CommonStatus;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * <p> @description 类目领域服务：创建、修改、防环与移动层级计算
 *
 * @author : 令小刚
 * @date : 2026-12-15
 **/

public final class CategoryDomainService {  // final 这个类不准备其其他类继承
    private CategoryDomainService() {  // 私有构造方法，不能 new
    }

    /* 名称校验与赋值 */
    public static Category create(String name, Category parent, Integer sort) {
        if (name == null || name.isBlank()) {  // 名称没传，或者全部为空白字符，抛出参数错误
            throw new BizException(ErrorCode.PARAM_ERROR);
        }

        Category category = new Category();
        category.setName(name.trim());  // 去掉名称首位空格，设置名称，返回对象

        if (parent == null) {  // 本次创建顶级类目
            category.setParentId(CategoryConstants.ROOT_PARENT_ID);
            category.setLevel(CategoryConstants.ROOT_LEVEL);  // 这一行是写了测试用例 debug 之后补上去的（顶级类目的层级必须是1）
        } else {
            assertEnabled(parent);
            category.setParentId(parent.getId());
            category.setLevel(parent.getLevel() + 1);
        }
        category.setSort(sort == null ? CategoryConstants.DEFAULT_SORT : sort);
        category.setStatus(CommonStatus.ENABLED);

        return category;
    }

    /* 检查类目是否存在且启用 */
    public static void assertEnabled(Category category) {
        if (category == null) {
            throw new BizException(ErrorCode.CATEGORY_NOT_FOUND);
        }

        if (category.getStatus() != CommonStatus.ENABLED) {  // 状态不是启用，抛异常
            throw new BizException(ErrorCode.FORBIDDEN);
        }
    }

    /* 修改类目基础信息，参数为 null时保留原值 */
    public static void updateBasicInfo(Category category, String name,
                                       Integer sort, CommonStatus status) {
        // 先校验，再赋值
        if (category == null) {
            throw new BizException(ErrorCode.CATEGORY_NOT_FOUND);
        }

        if (name != null && name.isBlank()) {
            throw new BizException(ErrorCode.PARAM_ERROR);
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

    /* 检查修改父类目是否会形成环 */
    public static void assertNoCycle(Long categoryId,
                                     Long newParentId,
                                     Map<Long, Category> categories) {
        if (categoryId == null || newParentId == null || categories == null) {  // 检查必要参数
            throw new BizException(ErrorCode.PARAM_ERROR);
        }

        Set<Long> visited = new HashSet<>(); // Set 不保存重复元素（经过记录）
        Long currentId = newParentId;  // 记录现在检查位置

        while (!Objects.equals(currentId, CategoryConstants.ROOT_PARENT_ID)) {  // 编号为 0L，才结束
            if (Objects.equals(currentId, categoryId)) {  // 检查是否遇到自己
                throw new BizException(ErrorCode.CATEGORY_CYCLE);
            }

            if (!visited.add(currentId)) {  // 检查有无重复经过同一个节点
                throw new BizException(ErrorCode.CATEGORY_CYCLE);
            }

            Category current = categories.get(currentId);  // 从 Map中取出当前类目
            if (current == null) {
                throw new BizException(ErrorCode.CATEGORY_NOT_FOUND);
            }

            // 取得父编号，向上走一步
            Long parentId = current.getParentId();
            if (parentId == null) {
                throw new BizException(ErrorCode.PARAM_ERROR);
            }
            currentId = parentId;
        }
    }

    /**
     * 计算移动后的层级计划，不修改传入的任何类目，也不访问数据库。
     *
     * <p>调用方一次性读取类目，以真实类目编号为 key 组成完整快照。
     * 本方法以原树层级一致为前提，不承担修复历史脏数据的职责。
     * 请求中未传 parentId 的“不修改”语义由应用层处理，不传入本方法。
     *
     * @param categoryId 要移动的类目编号，必须为正数
     * @param newParentId 新父编号，0 表示移到顶级，非 0 父类目必须启用
     * @param categories 按编号索引的完整类目快照
     * @return 目标及全部子孙的“编号 → 新层级”；不包含其他分支，结果只读
     */
    public static Map<Long, Integer> calculateLevelsAfterMove(
            Long categoryId, Long newParentId, Map<Long, Category> categories) {

        // 边界检查
        if (categoryId == null || categoryId <= 0
                || newParentId == null || newParentId < CategoryConstants.ROOT_PARENT_ID
                || categories == null) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }

        Category target = categories.get(categoryId);
        if (target == null) {
            throw new BizException(ErrorCode.CATEGORY_NOT_FOUND);  // 抛类目不存在异常
        }

        // 复用已有防环规则：只沿内存父链检查，不在循环内查询数据库。
        assertNoCycle(categoryId, newParentId, categories);
        int newLevel = CategoryConstants.ROOT_LEVEL;
        if (!Objects.equals(newParentId, CategoryConstants.ROOT_PARENT_ID)) {
            Category parent = categories.get(newParentId);
            assertEnabled(parent);
            newLevel = shiftedLevel(parent.getLevel(), 1L);
        }

        // 使用 long 计算差值和加法，避免 Integer 溢出后悄悄出现负层级。
        long delta = (long) newLevel - shiftedLevel(target.getLevel(), 0L);

        // 先建立父编号到子节点的索引，避免每处理一个节点都重新扫描全表。
        Map<Long, List<Category>> childrenByParent = new HashMap<>();
        for (Category category : categories.values()) {
            if (category == null) {
                throw new BizException(ErrorCode.PARAM_ERROR);
            }
            childrenByParent.computeIfAbsent(category.getParentId(), key -> new ArrayList<>())
                    .add(category);
        }

        Map<Long, Integer> levels = new HashMap<>();
        Deque<Category> pending = new ArrayDeque<>();
        pending.addLast(target);
        while (!pending.isEmpty()) {
            Category current = pending.removeFirst();
            if (levels.containsKey(current.getId())) {
                // 即使旧子树异常成环，也不能在遍历时无限循环。
                throw new BizException(ErrorCode.CATEGORY_CYCLE);
            }
            levels.put(current.getId(), shiftedLevel(current.getLevel(), delta));
            pending.addAll(childrenByParent.getOrDefault(current.getId(), List.of()));
        }

        // 这里只返回计算结果：父编号和层级的真正写入留给后续应用层事务。
        return Map.copyOf(levels);
    }

    /** 校验原层级与偏移结果，统一拒绝空值、非正数及 int 越界。 */
    private static int shiftedLevel(Integer level, long delta) {
        if (level == null || level < CategoryConstants.ROOT_LEVEL) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
        long result = level + delta;
        if (result < CategoryConstants.ROOT_LEVEL || result > Integer.MAX_VALUE) {
            throw new BizException(ErrorCode.PARAM_ERROR);
        }
        return (int) result;
    }
}
