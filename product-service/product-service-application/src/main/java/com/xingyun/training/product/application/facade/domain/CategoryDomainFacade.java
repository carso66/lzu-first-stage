package com.xingyun.training.product.application.facade.domain;

import com.xingyun.training.product.domain.aggregate.category.root.Category;

import java.util.List;
import java.util.function.Consumer;

/**
 * <p> @description 类目聚合的领域门面。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
public interface CategoryDomainFacade {

    /** 新增类目，返回已回填主键的类目。 */
    Category create(Category category);

    /** 根据主键获取类目，缺失时抛出类目不存在异常。 */
    Category getById(Long id);

    /** 局部修改类目。 */
    void update(Long id, Consumer<Category> changes);

    /** 读取按同级排序值和主键排序的全部类目节点。 */
    List<Category> findAll();
}
