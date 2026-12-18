package com.xingyun.training.product.domain.repository;

import com.xingyun.training.product.domain.model.category.Category;

import java.util.List;
import java.util.Optional;

/**
 * <p> @description 类目仓储接口。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
public interface CategoryRepository {

    Optional<Category> findById(Long id);

    /** 查询全部类目（一次查询，供 O(N) 建树与防环使用）。 */
    List<Category> findAll();

    Category save(Category category);

    /** 全字段更新（名称、父级、层级、排序、状态）。 */
    void update(Category category);

    /** 同一父级下除 excludeId 外是否已存在同名类目。 */
    boolean existsSiblingName(Long parentId, String name, Long excludeId);
}
