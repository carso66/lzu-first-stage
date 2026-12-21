package com.xingyun.training.product.application.facade.query;

import com.xingyun.training.product.client.response.SkuResponse;

/**
 * <p> @description SKU 读操作门面。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public interface SkuQueryFacade {

    /** 规格查询（实时价/库存/可售）。 */
    SkuResponse getSku(Long skuId);
}
