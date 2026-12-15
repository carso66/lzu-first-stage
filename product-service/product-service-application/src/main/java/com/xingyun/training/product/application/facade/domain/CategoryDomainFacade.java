package com.xingyun.training.product.application.facade.domain;

import com.xingyun.training.product.domain.aggregate.category.entity.CategoryAttribute;
import com.xingyun.training.product.domain.aggregate.category.root.Category;

import java.util.List;

/**
 * <p> @description 类目领域门面：单聚合原子能力组合、判空抛 BizException、跨聚合字段 enrich；
 * <p> 入参与返回值一律 Domain 对象，禁止出现 Request/Response/VO/PO（§三.2）。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public interface CategoryDomainFacade {

    /**
     * 创建类目并持久化。
     */
    Category create(Category category);

    /**
     * 更新类目（含改父级：内部做防成环校验与 level 重算）。
     */
    Category update(Category category);

    /**
     * 按 id 查询类目，不存在抛 CATEGORY_NOT_FOUND。
     *
     * @param id             类目 id
     * @param withAttributes 是否同时加载属性关系（未加载时 attributes 为空集合）
     */
    Category getById(Long id, boolean withAttributes);

    /**
     * 查询全部有效类目（树组装用，不加载属性关系）。
     */
    List<Category> listAll();

    /**
     * 覆盖保存类目属性关系：请求集合即最终集合，差集即解绑。
     */
    void overwriteAttributes(Long categoryId, List<CategoryAttribute> attributes);
}
