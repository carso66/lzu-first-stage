package com.xingyun.training.product.domain.repository;

import com.xingyun.training.product.domain.model.product.Sku;

import java.util.Optional;

/**
 * <p> @description SKU 仓储接口。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
public interface SkuRepository {

    Optional<Sku> findById(Long id);

    Sku save(Sku sku);

    /**
     * 条件更新扣减库存：UPDATE sku SET stock = stock - quantity WHERE id = ? AND stock >= ? AND status = 1。
     *
     * @return 影响行数 &gt; 0 表示扣减成功
     */
    boolean deductStock(Long skuId, int quantity);
}
