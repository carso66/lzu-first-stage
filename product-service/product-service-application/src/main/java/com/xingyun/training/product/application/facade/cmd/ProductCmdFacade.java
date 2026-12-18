package com.xingyun.training.product.application.facade.cmd;

import com.xingyun.training.product.client.request.ProductCreateRequest;
import com.xingyun.training.product.client.response.ProductResponse;

/**
 * <p> @description 商品写操作门面：发布、上下架、扣库存。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public interface ProductCmdFacade {

    /** 发布商品（校验卖家、类目、必填属性、SKU）。 */
    ProductResponse create(ProductCreateRequest request);

    /** 上架（复检类目、必填属性、可用 SKU）。 */
    void onShelf(Long id);

    /** 下架。 */
    void offShelf(Long id);

    /** 内部条件更新扣库存。 */
    boolean deductStock(Long skuId, int quantity);
}
