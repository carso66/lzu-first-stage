package com.xingyun.training.product.application.facade.query;

import com.xingyun.training.product.client.response.ProductResponse;
import com.xingyun.training.product.client.response.SkuResponse;
import com.xingyun.training.product.common.api.PageResult;

/**
 * <p> @description 商品读操作门面：详情、分页、内部 SKU 查询。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public interface ProductQueryFacade {

    /** 商品详情（含全部 SKU）。 */
    ProductResponse detail(Long id);

    /** 商品分页。 */
    PageResult<ProductResponse> page(int page, int size, String keyword, String status, Long categoryId);

    /** 内部 SKU 查询。 */
    SkuResponse getSku(Long skuId);
}
