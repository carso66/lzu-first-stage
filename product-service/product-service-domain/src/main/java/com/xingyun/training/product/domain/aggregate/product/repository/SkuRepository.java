package com.xingyun.training.product.domain.aggregate.product.repository;

import com.xingyun.training.product.domain.aggregate.product.entity.Sku;

import java.util.Optional;

/**
 * <p> @description SKU 仓储接口（方法签名在第 5 步补齐）。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public interface SkuRepository {
    Optional<Sku> findById(Long id);
    Sku save(Sku sku);
    boolean deductStock(Long skuId, int quantity);
}
