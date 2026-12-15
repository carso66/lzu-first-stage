package com.xingyun.training.product.domain.aggregate.category.repository;

import com.xingyun.training.product.domain.aggregate.category.entity.CategoryAttribute;
import com.xingyun.training.product.domain.aggregate.category.root.Category;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * <p> @description 类目仓储接口：按聚合建仓储，出入参均为聚合根；
 * <p> 「是否加载属性关系」由查询方法上的 withAttributes 开关决定，不再单独抽象查询方法；
 * <p> 无论是否加载，返回的聚合根都保证 attributes 非 null（未加载时为空集合）。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public interface CategoryRepository {

    /**
     * 按 id 查询类目。
     *
     * @param id             类目 id
     * @param withAttributes 是否同时加载属性关系
     */
    Optional<Category> findById(Long id, boolean withAttributes);

    /**
     * 查询全部有效类目，按 sort、id 升序（树组装用，固定 1 次 SQL；加载关系时再用 1 次 IN 查询）。
     *
     * @param withAttributes 是否同时加载属性关系
     */
    List<Category> findAll(boolean withAttributes);

    /**
     * 新增类目并回填主键；更新请走 {@link #update(Long, Consumer)}。
     */
    Category save(Category category);

    /**
     * 局部更新：只把发生变化的字段写回，禁止整对象覆盖。
     */
    void update(Long id, Consumer<Category> consumer);

    /**
     * 同级是否已存在同名类目（excludeId 用于修改时排除自身）。
     */
    boolean existsSiblingName(Long parentId, String name, Long excludeId);

    /**
     * 批量新增或更新属性关系（按 categoryId + attributeId 唯一）。
     */
    void saveAttributes(List<CategoryAttribute> attributes);

    /**
     * 批量删除属性关系（覆盖保存时的差集解绑）。
     */
    void removeAttributes(Long categoryId, Collection<Long> attributeIds);
}
