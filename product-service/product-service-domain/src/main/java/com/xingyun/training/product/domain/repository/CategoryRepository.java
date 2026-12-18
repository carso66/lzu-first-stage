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
    //按id查单条类目，并转化成领域对象
    Optional<Category> findById(Long id);
    //一次性查出所有类目
    List<Category> findAll();
    //新增类目
    Category save(Category category);

    void update(Long id, Consumer<Category> changes);
    boolean existsSiblingName(Long parentId, String name, Long excludeId);
}
