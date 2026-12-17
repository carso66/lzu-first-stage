package com.xingyun.training.product.application.facade.cmd;

import com.xingyun.training.product.client.request.ProductCreateRequest;
import com.xingyun.training.product.client.request.StockDeductRequest;
import com.xingyun.training.product.client.response.ProductResponse;

/** 商品生命周期及库存扣减写入用例。 */
public interface ProductCmdFacade {
    ProductResponse publish(ProductCreateRequest request);

    void onShelf(Long productId);

    void offShelf(Long productId);

    boolean deductStock(Long skuId, StockDeductRequest request);
}
