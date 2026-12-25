package com.xingyun.training.pay.infrastructure.port.rpc.product;

import feign.Response;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * 只声明支付域需要的商品窄契约，不引入 product-service-client 或扫描全部客户端。
 * 返回原始响应，由支付域适配器严格检查 HTTP、JSON、字段类型与业务码。
 */
@FeignClient(name = ProductProxyConstants.SERVICE_NAME, contextId = ProductProxyConstants.CONTEXT_ID,
        url = "${app.product-service.url:}", configuration = ProductFeignConfiguration.class)
public interface ProductProxy {

    /** 实时查询 SKU；响应由调用方负责关闭。 */
    @GetMapping(ProductProxyConstants.SKU_PATH)
    Response getSku(@PathVariable("skuId") Long skuId);

    /** 扣减指定数量库存；请求体仅 quantity，响应由调用方负责关闭。 */
    @PostMapping(ProductProxyConstants.SKU_DEDUCT_PATH)
    Response deductStock(@PathVariable("skuId") Long skuId, @RequestBody StockDeductPayload payload);

    /** 实时查询商品详情，支付域只消费其中的 id 与 name。 */
    @GetMapping(ProductProxyConstants.PRODUCT_PATH)
    Response getProduct(@PathVariable("id") Long productId);
}
