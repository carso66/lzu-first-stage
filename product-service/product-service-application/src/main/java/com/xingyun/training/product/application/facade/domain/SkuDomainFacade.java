package com.xingyun.training.product.application.facade.domain;

import com.xingyun.training.product.domain.model.product.Sku;
import java.util.List;

/** 协调 SKU 查询、保存与库存扣减。 */
public interface SkuDomainFacade {
    Sku getById(Long skuId);

    List<Sku> listByProductId(Long productId);

    List<Sku> listByProductIds(List<Long> productIds);

    void saveAll(List<Sku> skus);

    boolean deductStock(Long skuId, int quantity);
}
