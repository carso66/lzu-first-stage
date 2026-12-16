package com.xingyun.training.product.application.facade.query;

import com.xingyun.training.product.client.domain.response.product.ProductResponse;
import com.xingyun.training.product.client.domain.response.product.SkuResponse;
import com.xingyun.training.product.common.domain.dto.PageResult;

/**
 * <p> @description 商品读操作门面。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
public interface ProductQueryFacade {

    /** 查询商品详情。 */
    ProductResponse detail(Long id);

    /** 分页查询商品。 */
    PageResult<ProductResponse> page(
            int page,
            int size,
            String keyword,
            String status,
            Long categoryId);

    /** 查询交易规格。 */
    SkuResponse getSku(Long skuId);
}
