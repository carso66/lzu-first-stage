package com.xingyun.training.product.application.facade.domain;

import com.xingyun.training.product.domain.model.product.Sku;

/** SKU 领域门面。 */
public interface SkuDomainFacade {

    /** 查询 SKU 的实时价格和库存，规格不存在时抛出 SKU_NOT_FOUND。 */
    Sku getById(Long skuId);

    /** 按条件扣减库存，成功更新一行时返回 true。 */
    boolean deductStock(Long skuId, int quantity);

    /** 仅供已匹配原记录的回补使用。 */
    void restoreStock(Long skuId, int quantity);
}
