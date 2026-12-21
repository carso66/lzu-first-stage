package com.xingyun.training.product.application.facade.query;

import com.xingyun.training.product.client.response.ProductResponse;
import com.xingyun.training.product.client.response.SkuResponse;
import com.xingyun.training.product.common.api.PageResult;

/**
 * 商品查询门面。
 */
public interface ProductQueryFacade {

    /** 查询商品详情 */
    ProductResponse detail(Long id);

    /** 商品分页查询 */
    PageResult<ProductResponse> page(
            int page,
            int size,
            String keyword,
            String status,
            Long categoryId);

    /** 查询 SKU 实时价格及库存 */
    SkuResponse getSku(Long skuId);
}