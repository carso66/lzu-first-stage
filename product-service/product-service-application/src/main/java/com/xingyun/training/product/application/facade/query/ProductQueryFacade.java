package com.xingyun.training.product.application.facade.query;

import com.xingyun.training.product.client.request.ProductIdRequest;
import com.xingyun.training.product.client.request.ProductPageRequest;
import com.xingyun.training.product.client.request.SkuDetailRequest;
import com.xingyun.training.product.client.response.ProductResponse;
import com.xingyun.training.product.client.response.SkuResponse;
import com.xingyun.training.product.common.domain.dto.PageResult;

/**
 * <p> @description 商品读操作门面。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public interface ProductQueryFacade {

    /**
     * 商品详情：聚合根 + 全部 SKU。
     */
    ProductResponse detail(ProductIdRequest request);

    /**
     * 商品分页：支持名称关键字、状态、类目筛选。
     */
    PageResult<ProductResponse> page(ProductPageRequest request);

    /**
     * 内部 SKU 查询（供 W3 支付域）。
     */
    SkuResponse skuDetail(SkuDetailRequest request);
}
