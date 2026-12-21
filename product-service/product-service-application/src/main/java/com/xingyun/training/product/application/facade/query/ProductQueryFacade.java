package com.xingyun.training.product.application.facade.query;

import com.xingyun.training.product.client.response.ProductResponse;
import com.xingyun.training.product.common.domain.dto.PageResult;

/**
 * <p> @description 商品读操作门面。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public interface ProductQueryFacade {

    /** 商品详情（SPU + 全部 SKU）。 */
    ProductResponse detail(Long id);

    /** 商品分页（keyword/status/categoryId）。 */
    PageResult<ProductResponse> page(int page, int size, String keyword, String status, Long categoryId);
}
