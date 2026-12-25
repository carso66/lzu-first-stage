package com.xingyun.training.product.application.facade.cmd;

import com.xingyun.training.product.client.request.StockDeductRequest;
import com.xingyun.training.product.client.request.StockRestoreRequest;

/**
 * <p> @description SKU 写操作门面。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public interface SkuCmdFacade {

    /** 扣库存（条件更新防超卖，库存不足抛 4202）。 */
    boolean deductStock(Long skuId, StockDeductRequest request);

    /** 回补库存：带 deductRequestId 走幂等回补，不带编号仅卖家手动补库存。 */
    boolean restoreStock(Long skuId, StockRestoreRequest request);
}
