package com.xingyun.training.product.application.facade.domain;

import com.xingyun.training.product.domain.aggregate.category.root.Category;

import java.util.List;
import java.util.function.Consumer;

/**
 * <p> @description 类目领域门面。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public interface CategoryDomainFacade {

    /** 创建并持久化类目（算 level、同级不重名、父类启用校验）。 */
    Category create(Category category);

    /** 按 id 查类目，不存在抛 CATEGORY_NOT_FOUND(4001)。 */
    Category getById(Long id);

    /** 全量查询（sort 升序），供类目树 O(N) 组装与防环 nodeMap。 */
    List<Category> findAll();

    /** 同级类目名是否存在（排除 excludeId），定向查询，供 update 重名校验。 */
    boolean existsSiblingName(Long parentId, String name, Long excludeId);

    /** 局部更新类目（Consumer 差异字段；防环/重名由 Cmd 层校验后传入）。 */
    void update(Long id, Consumer<Category> consumer);
}
