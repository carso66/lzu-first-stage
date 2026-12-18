package com.xingyun.training.product.domain.repository;

import com.xingyun.training.product.domain.model.category.Category;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * <p> @description 类目仓储接口。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
public interface CategoryRepository {
    Optional<Category> findById(Long id);
    List<Category> findAll();
    Category save(Category category);
    void update(Long id, Consumer<Category> consumer);
    boolean existsSiblingName(Long parentId, String name, Long excludeId);
}
