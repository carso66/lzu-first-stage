package com.xingyun.training.pay.infrastructure.port.rpc.product;

import com.xingyun.training.product.client.request.StockDeductRequest;
import com.xingyun.training.product.client.request.StockRestoreRequest;
import com.xingyun.training.product.client.response.SkuResponse;
import com.xingyun.training.product.common.domain.response.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * <p> @description 调用 product-service 的 Feign 代理。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@FeignClient(name = "product-service", contextId = "productProxy")
public interface ProductProxy {

    @GetMapping("/internal/skus/{skuId}")
    ApiResponse<SkuResponse> getSku(@PathVariable("skuId") Long skuId);

    @PostMapping("/internal/skus/{skuId}/deduct")
    ApiResponse<Boolean> deductStock(@PathVariable("skuId") Long skuId,
                                     @RequestBody StockDeductRequest request);

    @PostMapping("/internal/skus/{skuId}/restore")
    ApiResponse<Boolean> restoreStock(@PathVariable("skuId") Long skuId,
                                      @RequestBody StockRestoreRequest request);
}
