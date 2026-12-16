package com.xingyun.training.product.application.facade.domain;

import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.domain.model.category.Category;

import java.util.List;

/**
 * <p> @description 类目领域门面：只操作 Category 聚合，封装父级/层级/防环规则与持久化。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public interface CategoryDomainFacade {

    /** 创建类目（自动计算层级、同级不重名、父级须启用）。 */
    Category create(String name, Long parentId, Integer sort);

    /** 局部更新类目（支持修改父级并重算层级、防成环）。 */
    Category update(Long id, Long parentId, String name, Integer sort, CommonStatus status);

    /** 按 id 查询，缺失抛 CATEGORY_NOT_FOUND。 */
    Category getById(Long id);

    /** 一次性查询全部类目（供 O(N) 建树与防环）。 */
    List<Category> findAll();
}
