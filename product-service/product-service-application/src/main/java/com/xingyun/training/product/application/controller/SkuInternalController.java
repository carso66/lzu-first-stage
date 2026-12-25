package com.xingyun.training.product.application.controller;

import com.xingyun.training.product.client.facade.ProductFacade;
import com.xingyun.training.product.client.request.StockDeductRequest;
import com.xingyun.training.product.client.request.StockRestoreRequest;
import com.xingyun.training.product.client.response.SkuResponse;
import com.xingyun.training.product.common.domain.constants.ProductApiConstants;
import com.xingyun.training.product.common.domain.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * <p> @description SKU 内部接口控制器（供 W3 交易侧调用）。
 *
 * @author : 训练项目组
 * @date : 2026-12-18
 **/
@Tag(name = "SKU 内部接口", description = "供交易侧调用的 SKU 规格查询、扣库存与回补库存")
@RestController
@RequestMapping(ProductApiConstants.SKU_INTERNAL_BASE)
public class SkuInternalController {

    private final ProductFacade productFacade;

    public SkuInternalController(ProductFacade productFacade) {
        this.productFacade = productFacade;
    }

    /** 规格查询（实时价/库存/可售）。 */
    @Operation(summary = "SKU 规格查询（内部）", description = "供交易侧调用，返回实时价格/库存/可售状态；SKU 不存在返回 404")
    @GetMapping(ProductApiConstants.PATH_SKU_DETAIL)
    public ApiResponse<SkuResponse> getSku(
            @Parameter(description = "SKU ID", example = "1")
            @PathVariable(ProductApiConstants.VAR_SKU_ID) Long skuId) {
        return productFacade.getSku(skuId);
    }

    /** 扣库存（条件更新防超卖）。 */
    @Operation(summary = "扣减库存（内部）", description = "供交易侧调用，条件更新防超卖；库存不足返回失败")
    @PostMapping(ProductApiConstants.PATH_DEDUCT)
    public ApiResponse<Boolean> deductStock(
            @Parameter(description = "SKU ID", example = "1")
            @PathVariable(ProductApiConstants.VAR_SKU_ID) Long skuId,
            @Valid @RequestBody StockDeductRequest request) {
        return productFacade.deductStock(skuId, request);
    }

    /** 回补库存（内部）。 */
    @Operation(summary = "回补库存（内部）", description = "供交易侧补偿或卖家手动补库存；带 deductRequestId 时幂等，不带时仅卖家可调")
    @PostMapping(ProductApiConstants.PATH_RESTORE)
    public ApiResponse<Boolean> restoreStock(
            @Parameter(description = "SKU ID", example = "1")
            @PathVariable(ProductApiConstants.VAR_SKU_ID) Long skuId,
            @Valid @RequestBody StockRestoreRequest request) {
        return productFacade.restoreStock(skuId, request);
    }
}
