package com.xingyun.training.product.application.facade.cmd;

import com.xingyun.training.product.client.request.ProductCreateRequest;
import com.xingyun.training.product.client.request.StockDeductRequest;
import com.xingyun.training.product.client.request.StockRestoreRequest;
import com.xingyun.training.product.client.response.ProductResponse;

/**
 * 商品写操作门面。
 */
public interface ProductCmdFacade {

    /** 发布商品，创建商品及规格 */
    ProductResponse publish(ProductCreateRequest request);

    /** 商品上架 */
    void onShelf(Long id);

    /** 商品下架 */
    void offShelf(Long id);

    /** 扣减指定 SKU 库存 */
    boolean deductStock(Long skuId, StockDeductRequest request);

    /** 回补并记录完成状态，与库存变化在同一事务。 */
    boolean restoreStock(Long skuId, StockRestoreRequest request);
}
