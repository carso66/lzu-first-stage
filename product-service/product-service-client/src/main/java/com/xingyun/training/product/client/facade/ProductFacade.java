package com.xingyun.training.product.client.facade;

import com.xingyun.training.product.client.request.AttributeTemplateCreateRequest;
import com.xingyun.training.product.client.request.CategoryCreateRequest;
import com.xingyun.training.product.client.request.CategoryUpdateRequest;
import com.xingyun.training.product.client.request.ProductCreateRequest;
import com.xingyun.training.product.client.request.StockDeductRequest;
import com.xingyun.training.product.client.response.AttributeTemplateResponse;
import com.xingyun.training.product.client.response.CategoryResponse;
import com.xingyun.training.product.client.response.ProductResponse;
import com.xingyun.training.product.client.response.SkuResponse;
import com.xingyun.training.product.common.api.ApiResponse;
import com.xingyun.training.product.common.api.PageResult;
import com.xingyun.training.product.common.constants.PageConstants;
import com.xingyun.training.product.common.constants.ProductApiConstants;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

/**
 * <p> @description 商品对外 Facade：类目/属性/商品/SKU/扣库存。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@FeignClient(name = "product-service", contextId = "productFacade")
public interface ProductFacade {

    @PostMapping(ProductApiConstants.CATEGORY_BASE)
    ApiResponse<CategoryResponse> createCategory(@RequestBody CategoryCreateRequest request);

    @PutMapping(ProductApiConstants.CATEGORY_ITEM)
    ApiResponse<CategoryResponse> updateCategory(@PathVariable("id") Long id,
                                                 @RequestBody CategoryUpdateRequest request);

    @GetMapping(ProductApiConstants.CATEGORY_TREE)
    ApiResponse<List<CategoryResponse>> categoryTree();

    @PostMapping(ProductApiConstants.ATTRIBUTE_TEMPLATES)
    ApiResponse<AttributeTemplateResponse> createAttributeTemplate(@RequestBody AttributeTemplateCreateRequest request);

    @GetMapping(ProductApiConstants.ATTRIBUTE_TEMPLATES)
    ApiResponse<List<AttributeTemplateResponse>> listAttributeTemplates(
            @RequestParam(name = PageConstants.PARAM_CATEGORY_ID, required = false) Long categoryId);

    @PostMapping(ProductApiConstants.PRODUCT_BASE)
    ApiResponse<ProductResponse> createProduct(@RequestBody ProductCreateRequest request);

    @GetMapping(ProductApiConstants.PRODUCT_ITEM)
    ApiResponse<ProductResponse> detail(@PathVariable("id") Long id);

    @GetMapping(ProductApiConstants.PRODUCT_PAGE)
    ApiResponse<PageResult<ProductResponse>> page(
            @RequestParam(name = PageConstants.PARAM_PAGE, defaultValue = PageConstants.DEFAULT_PAGE_TEXT) int page,
            @RequestParam(name = PageConstants.PARAM_SIZE, defaultValue = PageConstants.DEFAULT_SIZE_TEXT) int size,
            @RequestParam(name = PageConstants.PARAM_KEYWORD, required = false) String keyword,
            @RequestParam(name = PageConstants.PARAM_STATUS, required = false) String status,
            @RequestParam(name = PageConstants.PARAM_CATEGORY_ID, required = false) Long categoryId);

    @PutMapping(ProductApiConstants.PRODUCT_ON)
    ApiResponse<Void> onShelf(@PathVariable("id") Long id);

    @PutMapping(ProductApiConstants.PRODUCT_OFF)
    ApiResponse<Void> offShelf(@PathVariable("id") Long id);

    @GetMapping(ProductApiConstants.SKU_DETAIL)
    ApiResponse<SkuResponse> getSku(@PathVariable("skuId") Long skuId);

    @PostMapping(ProductApiConstants.SKU_DEDUCT)
    ApiResponse<Boolean> deductStock(@PathVariable("skuId") Long skuId,
                                     @RequestBody StockDeductRequest request);
}
