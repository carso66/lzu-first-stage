package com.xingyun.training.product.application.facade.domain;

import com.xingyun.training.product.domain.model.category.Category;

import java.util.List;
import java.util.function.Consumer;

/** 类目领域门面。 */
public interface CategoryDomainFacade {

    /** 保存新类目并返回带 ID 的类目。 */
    Category create(Category category);

    /** 按 ID 查询，类目不存在时抛出 CATEGORY_NOT_FOUND。 */
    Category getById(Long id);

    /** 一次查询全部类目，供组装类目树和检查父子关系使用。 */
    List<Category> findAll();

    /** 新增时 excludeId 传 null，修改时传自身 ID。 */
    boolean existsSiblingName(Long parentId, String name, Long excludeId);

    /** 在类目副本上应用修改，只更新变化的字段。 */
    void update(Long id, Consumer<Category> consumer);
}
