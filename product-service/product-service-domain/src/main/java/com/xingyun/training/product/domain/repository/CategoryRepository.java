package com.xingyun.training.product.domain.repository;

import com.xingyun.training.product.domain.model.category.Category;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * <p> @description 类目仓储接口。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public interface CategoryRepository {

    Optional<Category> findById(Long id);

    /** 查询全部类目（一次查询，供 O(N) 建树与防环使用）。 */
    List<Category> findAll();

    Category save(Category category);

    /** 仅更新 changedFields 指定的实际变化字段与 updatedAt。 */
    void update(Category category, Set<String> changedFields);

    /** 同一父级下除 excludeId 外是否已存在同名类目。 */
    boolean existsSiblingName(Long parentId, String name, Long excludeId);

    /** 是否存在以 parentId 为父类目的直接子类目。 */
    boolean existsByParentId(Long parentId);
}
