package com.xingyun.training.product.domain.service;

import com.xingyun.training.product.common.enums.category.CommonStatus;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.category.root.Category;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * <p> @description 类目领域规则（防成环、同级重名）。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public final class CategoryDomainService {

    private CategoryDomainService() {
    }

    /** 修改父类目防成环：沿 parentId 向上追溯，遇自身/重复抛 CATEGORY_CYCLE(4003)，父节点缺失/禁用抛 CATEGORY_NOT_FOUND(4001)。 */
    public static void checkNoCycle(Long targetId, Long newParentId, Map<Long, Category> nodeMap) {
        // 顶级类目（parentId = 0）无父节点，不存在成环
        if (newParentId == null || newParentId == 0) {
            return;
        }
        // 直接指向自身
        if (newParentId.equals(targetId)) {
            throw new BizException(ProductServiceErrorCode.CATEGORY_CYCLE);
        }
        // 父类目须存在且启用
        Category parent = nodeMap == null ? null : nodeMap.get(newParentId);
        if (parent == null || parent.getStatus() != CommonStatus.ENABLED) {
            throw new BizException(ProductServiceErrorCode.CATEGORY_NOT_FOUND);
        }
        // 沿 parentId 向上追溯：遇到自身或重复节点即已成环
        Set<Long> visited = new HashSet<>();
        Long cursor = newParentId;
        while (cursor != null && cursor != 0) {
            if (cursor.equals(targetId)) {
                throw new BizException(ProductServiceErrorCode.CATEGORY_CYCLE);
            }
            if (!visited.add(cursor)) {
                throw new BizException(ProductServiceErrorCode.CATEGORY_CYCLE);
            }
            Category node = nodeMap.get(cursor);
            if (node == null) {
                break;
            }
            cursor = node.getParentId();
        }
    }

    /** 同级重名校验：同 parentId 下 name 已存在（排除 excludeId）抛 CATEGORY_NAME_EXISTS(4002)。 */
    public static void assertSiblingNameUnique(List<Category> siblings, String name, Long excludeId) {
        if (siblings == null || name == null) {
            return;
        }
        boolean exists = siblings.stream()
                .anyMatch(c -> name.equals(c.getName())
                        && (excludeId == null || !excludeId.equals(c.getId())));
        if (exists) {
            throw new BizException(ProductServiceErrorCode.CATEGORY_NAME_EXISTS);
        }
    }
}
