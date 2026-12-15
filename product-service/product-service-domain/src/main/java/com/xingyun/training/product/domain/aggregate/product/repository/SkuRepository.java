package com.xingyun.training.product.domain.aggregate.product.repository;

import com.xingyun.training.product.domain.aggregate.product.entity.Sku;

import java.util.Optional;

/**
 * <p> @description SKU 仓储接口：只承载「按 id 读取」与「条件更新扣库存」两项能力；
 * <p> SKU 的写入属于 Product 聚合整体落库，统一走 ProductRepository.save，避免同一聚合出现两条写路径。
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
     * 条件更新扣减库存：stock >= quantity 且 status = 1 才扣，返回是否扣减成功。
     */
    boolean deductStock(Long skuId, int quantity);
}
