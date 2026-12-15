package com.xingyun.training.product.domain.aggregate.product.repository;

import com.xingyun.training.product.common.domain.dto.PageResult;
import com.xingyun.training.product.domain.aggregate.product.root.Product;

import java.util.Optional;

/**
 * <p> @description 商品仓储接口：按聚合建仓储，读取时一并装配聚合内 SKU。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public interface ProductRepository {

    /**
     * 按 id 查询商品聚合（含全部 SKU）。
     */
    Optional<Product> findById(Long id);

    /**
     * 分页查询商品，支持名称关键字、状态与类目筛选。
     */
    PageResult<Product> page(int page, int size, String keyword, String status, Long categoryId);

    /**
     * 新增商品并回填主键。
     */
    Product save(Product product);

    /**
     * 只更新售卖状态（单字段更新，禁止整对象覆盖）。
     */
    void updateStatus(Long id, String status);
}
