package com.xingyun.training.product.domain.aggregate.category.repository;

import com.xingyun.training.product.domain.aggregate.category.entity.CategoryAttribute;
import com.xingyun.training.product.domain.aggregate.category.root.Category;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * <p> @description 类目仓储接口：按聚合建仓储，出入参均为聚合并/聚合内实体（§四.3）；
 * <p> 「类目-属性关系」属本聚合，读写也在本仓储（D20），不为关系表单开仓储。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public interface CategoryRepository {

    /**
     * 按 id 查询类目（不加载属性关系）。
     */
    Optional<Category> findById(Long id);

    /**
     * 查询全部有效类目，按 sort、id 升序（树组装用，固定 1 次 SQL）。
     */
    List<Category> findAll();

    /**
     * 新增类目并回填主键；更新请走 {@link #update(Long, Consumer)}。
     */
    Category save(Category category);

    /**
     * 局部更新：只把发生变化且非空的字段写回，禁止整对象覆盖。
     */
    void update(Long id, Consumer<Category> consumer);

    /**
     * 同级是否已存在同名类目（excludeId 用于修改时排除自身）。
     */
    boolean existsSiblingName(Long parentId, String name, Long excludeId);

    /**
     * 查询类目已挂载的属性关系。
     */
    List<CategoryAttribute> findAttributes(Long categoryId);

    /**
     * 批量新增或更新属性关系（按 categoryId + attributeId 唯一）。
     */
    void saveAttributes(List<CategoryAttribute> attributes);

    /**
     * 批量删除属性关系（覆盖保存时的差集解绑）。
     */
    void removeAttributes(Long categoryId, Collection<Long> attributeIds);
}
