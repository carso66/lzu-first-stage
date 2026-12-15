package com.xingyun.training.product.domain.aggregate.product.repository;

import com.xingyun.training.product.domain.aggregate.product.entity.Sku;

import java.util.List;
import java.util.Optional;

/**
 * <p> @description SKU 仓储接口：聚合内实体的持久化与条件更新。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public interface SkuRepository {

    /**
     * 按 id 查询 SKU。
     */
    Optional<Sku> findById(Long id);

    /**
     * 批量新增 SKU 并回填主键。
     */
    List<Sku> saveAll(List<Sku> skus);

    /**
     * 条件更新扣减库存：stock >= quantity 且 status = 1 才扣，返回是否扣减成功。
     */
    boolean deductStock(Long skuId, int quantity);
}
