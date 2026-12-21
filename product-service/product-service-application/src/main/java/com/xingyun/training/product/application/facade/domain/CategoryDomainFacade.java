package com.xingyun.training.product.application.facade.domain;

import com.xingyun.training.product.domain.aggregate.category.root.Category;
import java.util.List;
import java.util.function.Consumer;

/**
 * 类目领域门面，提供查询、新增及差异更新能力。
 */
public interface CategoryDomainFacade {

    /** 按编号取得类目，不存在时抛出业务异常 */
    Category getById(Long id);

    /** 检查同级重名后保存新类目。 */
    Category create(Category category);

    /** 查询全部类目，返回平铺列表 */
    List<Category> findAll();

    /** 检查最终父编号和名称的唯一性，修改时排除目标自身。 */
    void assertSiblingNameAvailable(Long parentId, String name, Long excludeId);

    /** 转交仓储执行单节点差异更新，事务边界由 Cmd 统一管理。 */
    void update(Long id, Consumer<Category> consumer);
}
