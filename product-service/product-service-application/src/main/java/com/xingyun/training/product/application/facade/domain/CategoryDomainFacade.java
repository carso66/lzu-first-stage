package com.xingyun.training.product.application.facade.domain;

import com.xingyun.training.product.domain.aggregate.category.root.Category;

/**
 * 类目领域门面，提供查询和新增能力。
 */
public interface CategoryDomainFacade {

    /** 按编号取得类目，不存在时抛出业务异常 */
    Category getById(Long id);

    /** 检查同级重名后保存新类目。 */
    Category create(Category category);
}