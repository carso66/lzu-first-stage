package com.xingyun.training.product.client.facade;

import com.xingyun.training.product.client.domain.request.product.ProductCreateRequest;
import com.xingyun.training.product.client.domain.request.product.StockDeductRequest;
import com.xingyun.training.product.client.domain.request.product.StockRestoreRequest;
import com.xingyun.training.product.client.domain.response.product.ProductResponse;
import com.xingyun.training.product.client.domain.response.product.SkuResponse;
import com.xingyun.training.product.common.domain.constants.PageConstants;
import com.xingyun.training.product.common.domain.constants.ProductApiConstants;
import com.xingyun.training.product.common.domain.dto.PageResult;
import com.xingyun.training.product.common.domain.response.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * <p> @description 商品对外 HTTP 与 Feign 契约。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
@FeignClient(name = "product-service", contextId = "productFacade")
public interface ProductFacade {

    /** 发布商品。 */
    @PostMapping(ProductApiConstants.PRODUCTS)
    ApiResponse<ProductResponse> createProduct(@RequestBody ProductCreateRequest request);

    /** 查询商品详情。 */
    @GetMapping(ProductApiConstants.PRODUCT_DETAIL)
    ApiResponse<ProductResponse> detail(@PathVariable("id") Long id);

    /** 分页查询商品。 */
    @GetMapping(ProductApiConstants.PRODUCT_PAGE)
    ApiResponse<PageResult<ProductResponse>> page(
            @RequestParam(name = PageConstants.PARAM_PAGE, defaultValue = PageConstants.DEFAULT_PAGE_TEXT) int page,
            @RequestParam(name = PageConstants.PARAM_SIZE, defaultValue = PageConstants.DEFAULT_SIZE_TEXT) int size,
            @RequestParam(name = PageConstants.PARAM_KEYWORD, required = false) String keyword,
            @RequestParam(name = PageConstants.PARAM_STATUS, required = false) String status,
            @RequestParam(name = PageConstants.PARAM_CATEGORY_ID, required = false) Long categoryId);

    /** 上架商品。 */
    @PutMapping(ProductApiConstants.PRODUCT_ON)
    ApiResponse<Void> onShelf(@PathVariable("id") Long id);

    /** 下架商品。 */
    @PutMapping(ProductApiConstants.PRODUCT_OFF)
    ApiResponse<Void> offShelf(@PathVariable("id") Long id);

    /** 查询交易规格。 */
    @GetMapping(ProductApiConstants.SKU_DETAIL)
    ApiResponse<SkuResponse> getSku(@PathVariable("skuId") Long skuId);

    /** 扣减规格库存。 */
    @PostMapping(ProductApiConstants.SKU_DEDUCT)
    ApiResponse<Boolean> deductStock(
            @PathVariable("skuId") Long skuId,
            @RequestBody StockDeductRequest request);

    /** 回补单个 SKU 的库存。 */
    @PostMapping(ProductApiConstants.SKU_RESTORE)
    ApiResponse<Boolean> restoreStock(
            @PathVariable("skuId") Long skuId,
            @RequestBody StockRestoreRequest request);
}
