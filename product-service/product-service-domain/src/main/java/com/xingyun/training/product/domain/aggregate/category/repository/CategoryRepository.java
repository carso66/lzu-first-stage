package com.xingyun.training.product.domain.aggregate.category.repository;

import com.xingyun.training.product.domain.aggregate.category.root.Category;

import java.util.List;
import java.util.Optional;

/**
 * <p> @description 类目仓储接口（方法签名在第 5 步补齐）。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public interface CategoryRepository {
    Optional<Category> findById(Long id);
    List<Category> findAll();
    Category save(Category category);
    void update(Category category);
    boolean existsSiblingName(Long parentId, String name, Long excludeId);
}
