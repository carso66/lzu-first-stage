package com.xingyun.training.product.application.facade.query;

import com.xingyun.training.product.client.response.ProductResponse;
import com.xingyun.training.product.client.response.SkuResponse;
import com.xingyun.training.product.common.api.PageResult;

/** 商品和内部 SKU 查询用例。 */
public interface ProductQueryFacade {
    ProductResponse detail(Long productId);

    PageResult<ProductResponse> page(int page, int size, String keyword, String status, Long categoryId);

    SkuResponse getSku(Long skuId);
}
