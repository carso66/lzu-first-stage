package com.xingyun.training.product.application.controller;

import com.xingyun.training.product.client.facade.ProductFacade;
import com.xingyun.training.product.client.request.StockDeductRequest;
import com.xingyun.training.product.client.response.SkuResponse;
import com.xingyun.training.product.common.api.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * <p> @description 内部 SKU 控制器：供交易支付域查询与扣库存。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@RestController
@RequestMapping("/internal/skus")
public class SkuController {

    private final ProductFacade productFacade;

    public SkuController(ProductFacade productFacade) {
        this.productFacade = productFacade;
    }

    /** 内部 SKU 查询。 */
    @GetMapping("/{skuId}")
    public ApiResponse<SkuResponse> getSku(@PathVariable("skuId") Long skuId) {
        return productFacade.getSku(skuId);
    }

    /** 内部扣库存（条件更新）。 */
    @PostMapping("/{skuId}/deduct")
    public ApiResponse<Boolean> deductStock(@PathVariable("skuId") Long skuId,
                                            @Valid @RequestBody StockDeductRequest request) {
        return productFacade.deductStock(skuId, request);
    }
}
