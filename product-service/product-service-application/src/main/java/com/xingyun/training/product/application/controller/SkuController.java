package com.xingyun.training.product.application.controller;

import com.xingyun.training.product.application.converter.ProductRequestConverter;
import com.xingyun.training.product.application.converter.ProductVOConverter;
import com.xingyun.training.product.application.domain.request.product.StockDeductRequestVO;
import com.xingyun.training.product.application.domain.request.product.StockRestoreRequestVO;
import com.xingyun.training.product.application.domain.response.product.SkuResponseVO;
import com.xingyun.training.product.client.facade.ProductFacade;
import com.xingyun.training.product.common.domain.constants.ProductApiConstants;
import com.xingyun.training.product.common.domain.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * <p> @description 交易规格 HTTP 入口。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
@Tag(name = "交易规格接口")
@RestController
@RequiredArgsConstructor
public class SkuController {

    private final ProductFacade facade;

    /** 查询交易规格。 */
    @Operation(summary = "查询交易规格")
    @GetMapping(ProductApiConstants.SKU_DETAIL)
    public ApiResponse<SkuResponseVO> getSku(@PathVariable("skuId") Long skuId) {
        var response = facade.getSku(skuId);
        return ProductVOConverter.INSTANCE.toSkuResponse(response);
    }

    /** 扣减规格库存。 */
    @Operation(summary = "扣减规格库存")
    @PostMapping(ProductApiConstants.SKU_DEDUCT)
    public ApiResponse<Boolean> deductStock(
            @PathVariable("skuId") Long skuId,
            @Valid @RequestBody StockDeductRequestVO vo) {
        return facade.deductStock(skuId, ProductRequestConverter.INSTANCE.toRequest(vo));
    }

    /** 回补单个 SKU 的库存。 */
    @Operation(summary = "回补规格库存")
    @PostMapping(ProductApiConstants.SKU_RESTORE)
    public ApiResponse<Boolean> restoreStock(
            @PathVariable("skuId") Long skuId,
            @Valid @RequestBody StockRestoreRequestVO vo) {
        return facade.restoreStock(skuId, ProductRequestConverter.INSTANCE.toRequest(vo));
    }
}
