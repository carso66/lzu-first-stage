package com.xingyun.training.product.domain.aggregate.category.repository;

import com.xingyun.training.product.domain.aggregate.category.root.Category;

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

    /** 按照编号查询，找不到时返回 Optional.empty() */
    Optional<Category> findById(Long id);

    /** 查询全部类目，无数据时返回空列表 */
    List<Category> findAll();

    /** 新增类目，保存后回填生成的编号。 */
    Category save(Category category);

    /** 按指定操作局部修改类目 */
    void update(Long id, Consumer<Category> consumer);  // 接收一个 Category 并对他执行操作，不返回结果。

    /** 检查同一父节点是否存在同名类目，可排除指定编号 */
    boolean existsSiblingName(Long parentId, String name, Long excludeId);
}
