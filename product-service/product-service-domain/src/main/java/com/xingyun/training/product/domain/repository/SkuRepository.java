package com.xingyun.training.product.domain.repository;

import com.xingyun.training.product.domain.model.product.Sku;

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
    List<Sku> findByProductId(Long productId);
    List<Sku> findByProductIds(List<Long> productIds);
    Sku save(Sku sku);
    void saveAll(List<Sku> skus);
    boolean deductStock(Long skuId, int quantity);
}
