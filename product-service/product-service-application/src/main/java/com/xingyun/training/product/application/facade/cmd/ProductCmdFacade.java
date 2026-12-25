package com.xingyun.training.product.application.facade.cmd;

import com.xingyun.training.product.client.domain.request.product.ProductCreateRequest;
import com.xingyun.training.product.client.domain.request.product.StockDeductRequest;
import com.xingyun.training.product.client.domain.request.product.StockRestoreRequest;
import com.xingyun.training.product.client.domain.response.product.ProductResponse;

/**
 * <p> @description 商品写操作门面。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
public interface ProductCmdFacade {

    /** 发布商品。 */
    ProductResponse createProduct(ProductCreateRequest request);

    /** 上架商品。 */
    void onShelf(Long id);

    /** 下架商品。 */
    void offShelf(Long id);

    /** 扣减规格库存。 */
    boolean deductStock(Long skuId, StockDeductRequest request);

    /** 回补单个 SKU 的库存。 */
    boolean restoreStock(Long skuId, StockRestoreRequest request);
}
