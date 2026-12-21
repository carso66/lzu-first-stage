package com.xingyun.training.product.application.facade.domain;

import com.xingyun.training.product.domain.aggregate.product.entity.Sku;

/**
 * <p> @description SKU 领域门面。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public interface SkuDomainFacade {

    /** 按 id 查 SKU，不存在抛 SKU_NOT_FOUND(4201)。 */
    Sku getById(Long id);

    /** 扣库存：先判存在(4201)，再条件更新，影响行数 0 抛 STOCK_NOT_ENOUGH(4202)。 */
    boolean deductStock(Long skuId, int quantity);
}
