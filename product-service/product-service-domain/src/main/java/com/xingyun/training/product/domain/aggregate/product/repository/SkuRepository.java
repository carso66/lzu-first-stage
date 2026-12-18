package com.xingyun.training.product.domain.aggregate.product.repository;

import com.xingyun.training.product.domain.aggregate.product.entity.Sku;

import java.util.List;
import java.util.Optional;

/**
 * <p> @description SKU 仓储接口。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
public interface SkuRepository {
    Optional<Sku> findById(Long id);

    List<Sku> listByProductId(Long productId);

    List<Sku> listByProductIds(List<Long> productIds);

    Sku save(Sku sku);

    boolean deductStock(Long skuId, int quantity);
}
