package com.xingyun.training.product.infrastructure.db.converter;

import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.domain.model.category.Category;
import com.xingyun.training.product.infrastructure.db.entity.CategoryPO;

/**
 * <p> @description 类目 Domain <-> PO 转换器（静态 INSTANCE）。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public final class CategoryPOConverter {

    /** 静态转换器实例。 */
    public static final CategoryPOConverter INSTANCE = new CategoryPOConverter();

    private CategoryPOConverter() {
    }

    /** 领域对象转 PO。 */
    public CategoryPO toPO(Category category) {
        if (category == null) {
            return null;
        }
        CategoryPO po = new CategoryPO();
        po.setId(category.getId());
        po.setParentId(category.getParentId());
        po.setName(category.getName());
        po.setLevel(category.getLevel());
        po.setSort(category.getSort());
        po.setStatus(category.getStatus() == null ? null : category.getStatus().getCode());
        po.setCreatedAt(category.getCreatedAt());
        po.setUpdatedAt(category.getUpdatedAt());
        po.setVersion(category.getVersion());
        return po;
    }

    /** PO 转领域对象。 */
    public Category toDomain(CategoryPO po) {
        if (po == null) {
            return null;
        }
        Category category = new Category();
        category.setId(po.getId());
        category.setParentId(po.getParentId());
        category.setName(po.getName());
        category.setLevel(po.getLevel());
        category.setSort(po.getSort());
        category.setStatus(po.getStatus() == null ? null : CommonStatus.from(po.getStatus()));
        category.setCreatedAt(po.getCreatedAt());
        category.setUpdatedAt(po.getUpdatedAt());
        category.setVersion(po.getVersion());
        return category;
    }
}