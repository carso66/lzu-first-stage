package com.xingyun.training.product.domain.service;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.domain.model.category.Category;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 类目领域规则。调用方准备好类目数据，这里只判断业务规则。 */
public final class CategoryDomainService {

    private CategoryDomainService() {
    }

    /** 选了具体类目时，先确认它存在，再检查启用状态。 */
    public static void assertEnabled(Category category) {
        if (category == null) {
            throw new BizException(ErrorCode.CATEGORY_NOT_FOUND);
        }
        if (category.getStatus() != CommonStatus.ENABLED) {
            throw new BizException(ErrorCode.PARAM_ERROR, "类目未启用");
        }
    }

    /** exists 是仓储查到的同级重名结果。修改时，查询需排除当前类目。 */
    public static void assertNameUnique(boolean exists) {
        if (exists) {
            throw new BizException(ErrorCode.CATEGORY_NAME_EXISTS);
        }
    }

    /** 从新父节点向上找。遇到自己或重复的节点都说明有环。 */
    public static void assertNoCycle(Long categoryId, Long newParentId, List<Category> categories) {
        if (newParentId == null || newParentId == 0L) {
            return;
        }

        Map<Long, Category> byId = new HashMap<>();
        for (Category category : categories) {
            byId.put(category.getId(), category);
        }

        Set<Long> visited = new HashSet<>();
        Long currentId = newParentId;
        while (currentId != null && currentId != 0L) {
            if (currentId.equals(categoryId) || !visited.add(currentId)) {
                throw new BizException(ErrorCode.CATEGORY_CYCLE);
            }
            Category current = byId.get(currentId);
            if (current == null) {
                throw new BizException(ErrorCode.CATEGORY_NOT_FOUND);
            }
            currentId = current.getParentId();
        }
    }

    /** 只有顶级类目传 null。非顶级类目的父节点由门面查出并校验。 */
    public static int calculateLevel(Category parent) {
        if (parent == null) {
            return 1;
        }
        return parent.getLevel() + 1;
    }
}
