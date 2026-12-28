package com.xingyun.training.product.domain.service;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.domain.model.category.Category;
import com.xingyun.training.product.domain.repository.CategoryRepository;

import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** 校验类目层级、重名和成环。 */
public final class CategoryDomainService {
    public static final long ROOT_PARENT_ID = 0L;
    private static final int ROOT_LEVEL = 1;

    private CategoryDomainService() {
    }

    /** 根类目是第一层，其他类目比父类目多一层。 */
    public static int resolveLevel(Long parentId, Map<Long, Category> categoriesById) {
        if (Objects.equals(ROOT_PARENT_ID, parentId)) {
            return ROOT_LEVEL;
        }
        Category parent = categoriesById.get(parentId);
        if (parent == null) {
            throw new BizException(ErrorCode.CATEGORY_NOT_FOUND);
        }
        if (parent.getStatus() != CommonStatus.ENABLED) {
            throw new BizException(ErrorCode.PARAM_ERROR, "父类目必须启用");
        }
        return parent.getLevel() + 1;
    }

    /** 改名时排除自己，同一个父类目下的其他名字必须不同。 */
    public static void checkSiblingName(Long parentId, String name, Long excludeId, CategoryRepository repository) {
        if (repository.existsSiblingName(parentId, name, excludeId)) {
            throw new BizException(ErrorCode.CATEGORY_NAME_EXISTS);
        }
    }

    /** 从候选父类目一路向上找，遇见当前类目或重复节点就说明有环。 */
    public static void checkNoCycle(Long categoryId, Long newParentId, Map<Long, Category> categoriesById) {
        Set<Long> visited = new HashSet<>();
        Long ancestorId = newParentId;
        while (!Objects.equals(ROOT_PARENT_ID, ancestorId)) {
            if (Objects.equals(categoryId, ancestorId) || !visited.add(ancestorId)) {
                throw new BizException(ErrorCode.CATEGORY_CYCLE);
            }
            Category ancestor = categoriesById.get(ancestorId);
            if (ancestor == null) {
                throw new BizException(ErrorCode.CATEGORY_NOT_FOUND);
            }
            ancestorId = ancestor.getParentId();
        }
    }
}
