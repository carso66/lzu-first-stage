package com.xingyun.training.product.application.controller;

import com.xingyun.training.product.application.converter.ProductRequestConverter;
import com.xingyun.training.product.application.converter.ProductVOConverter;
import com.xingyun.training.product.application.domain.request.sku.StockDeductRequestVO;
import com.xingyun.training.product.application.domain.response.product.SkuVO;
import com.xingyun.training.product.client.facade.ProductFacade;
import com.xingyun.training.product.client.response.SkuResponse;
import com.xingyun.training.product.common.api.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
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
@Tag(name = "内部 SKU 接口", description = "供交易支付域查询 SKU 与条件更新扣库存")
@RestController
@RequestMapping("/internal/skus")
public class SkuController {

    private final ProductFacade productFacade;

    public SkuController(ProductFacade productFacade) {
        this.productFacade = productFacade;
    }

    /** 内部 SKU 查询。 */
    @Operation(summary = "查询 SKU", description = "返回实时 productStatus/status/stock/available")
    @GetMapping("/{skuId}")
    public ApiResponse<SkuVO> getSku(@PathVariable("skuId") Long skuId) {
        ApiResponse<SkuResponse> response = productFacade.getSku(skuId);
        return ApiResponse.success(ProductVOConverter.INSTANCE.toSkuVO(response.getData()));
    }

    /** 内部扣库存（条件更新）。 */
    @Operation(summary = "扣减库存", description = "仅 ON 商品的启用 SKU 可扣；404/4201 SKU 不存在，409/4202 不可扣")
    @PostMapping("/{skuId}/deduct")
    public ApiResponse<Boolean> deductStock(@PathVariable("skuId") Long skuId,
                                            @Valid @RequestBody StockDeductRequestVO vo) {
        return productFacade.deductStock(skuId, ProductRequestConverter.INSTANCE.toRequest(vo));
    }
}
