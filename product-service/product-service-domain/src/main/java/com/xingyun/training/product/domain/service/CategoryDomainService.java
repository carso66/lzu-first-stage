package com.xingyun.training.product.domain.service;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.domain.constants.CategoryConstants;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import com.xingyun.training.product.common.model.CommonStatus;

import java.util.Map;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * <p> @description 类目领域服务：创建与状态校验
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
        category.setName(name.trim());  // 去掉名称收尾空格，设置名称，返回对象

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
}
