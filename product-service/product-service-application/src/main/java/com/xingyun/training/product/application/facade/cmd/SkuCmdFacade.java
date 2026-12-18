package com.xingyun.training.product.application.facade.cmd;

import com.xingyun.training.product.client.request.StockDeductRequest;

/**
 * <p> @description SKU 写操作门面。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public interface SkuCmdFacade {

    /** 扣库存（条件更新防超卖，库存不足抛 4202）。 */
    boolean deductStock(Long skuId, StockDeductRequest request);
}
