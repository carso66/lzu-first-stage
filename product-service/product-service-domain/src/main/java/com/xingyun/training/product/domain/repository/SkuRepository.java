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
    Sku save(Sku sku);
    boolean deductStock(Long skuId, int quantity);
    List<Sku> listByProductIds(List<Long> productIds);

    /** 不检查可售状态，原子加回库存并检查整数上限。 */
    boolean restoreStock(Long skuId, int quantity);
}
