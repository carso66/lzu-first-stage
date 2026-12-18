package com.xingyun.training.product.domain.aggregate.category.repository;

import com.xingyun.training.product.domain.aggregate.category.root.Category;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * <p> @description 类目仓储接口。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
public interface CategoryRepository {

    /** 按主键查询类目。 */
    Optional<Category> findById(Long id);

    /** 查询完整类目树的节点，按排序值和主键升序排列。无数据时返回空列表。 */
    List<Category> findAll();

    /** 在事务内按主键升序加锁查询全部类目，用于并发修改父链时防成环复核。 */
    List<Category> findAllForUpdate();

    /** 新增类目，返回已回填主键的类目。 */
    Category save(Category category);

    /** 根据传入的变更局部更新类目。 */
    void update(Long id, Consumer<Category> changes);

    /** 检查同级类目是否重名，修改时通过 excludeId 排除自身。 */
    boolean existsSiblingName(Long parentId, String name, Long excludeId);
}
