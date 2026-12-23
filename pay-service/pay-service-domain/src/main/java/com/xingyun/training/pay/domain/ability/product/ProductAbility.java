package com.xingyun.training.pay.domain.ability.product;

import com.xingyun.training.pay.domain.aggregate.order.valueobject.SkuInfo;

/**
 * <p> @description 商品域能力端口：查 SKU/扣库存。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
public interface ProductAbility {
    SkuInfo getSku(Long skuId);
    boolean deductStock(Long skuId, int quantity);
}
