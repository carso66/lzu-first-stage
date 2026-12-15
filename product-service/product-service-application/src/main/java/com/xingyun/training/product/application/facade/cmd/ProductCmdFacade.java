package com.xingyun.training.product.application.facade.cmd;

import com.xingyun.training.product.client.request.ProductCreateRequest;
import com.xingyun.training.product.client.request.ProductIdRequest;
import com.xingyun.training.product.client.request.StockDeductRequest;
import com.xingyun.training.product.client.response.ProductResponse;

/**
 * <p> @description 商品写操作门面：多聚合校验跨服务调用在此编排，事务边界由实现类承担。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
public interface ProductCmdFacade {

    /**
     * 发布商品：校验卖家启用、类目启用、必填属性齐全、至少 1 个 SKU，落库为 DRAFT。
     */
    ProductResponse create(ProductCreateRequest request);

    /**
     * 上架：复检类目、必填属性与至少 1 个可用 SKU。
     */
    void onShelf(ProductIdRequest request);

    /**
     * 下架：直接置为 OFF，不影响历史订单。
     */
    void offShelf(ProductIdRequest request);

    /**
     * 内部扣库存：条件更新，影响行数为 0 时区分 SKU 不存在与库存不足。
     */
    Boolean deductStock(StockDeductRequest request);
}
