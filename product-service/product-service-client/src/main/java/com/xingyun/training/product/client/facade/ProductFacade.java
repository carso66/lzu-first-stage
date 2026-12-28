package com.xingyun.training.product.client.facade;

import com.xingyun.training.product.client.request.AttributeTemplateCreateRequest;
import com.xingyun.training.product.client.request.CategoryCreateRequest;
import com.xingyun.training.product.client.request.CategoryUpdateRequest;
import com.xingyun.training.product.client.request.ProductCreateRequest;
import com.xingyun.training.product.client.request.StockDeductRequest;
import com.xingyun.training.product.client.request.StockRestoreRequest;
import com.xingyun.training.product.client.response.AttributeTemplateResponse;
import com.xingyun.training.product.client.response.CategoryResponse;
import com.xingyun.training.product.client.response.ProductResponse;
import com.xingyun.training.product.client.response.SkuResponse;
import com.xingyun.training.product.common.api.ApiResponse;
import com.xingyun.training.product.common.api.PageResult;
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

    @PostMapping("/api/categories")
    ApiResponse<CategoryResponse> createCategory(@RequestBody CategoryCreateRequest request);

    @PutMapping("/api/categories/{id}")
    ApiResponse<CategoryResponse> updateCategory(@PathVariable("id") Long id,
                                                 @RequestBody CategoryUpdateRequest request);

    @GetMapping("/api/categories/tree")
    ApiResponse<List<CategoryResponse>> categoryTree();

    @PostMapping("/api/attribute-templates")
    ApiResponse<AttributeTemplateResponse> createAttributeTemplate(@RequestBody AttributeTemplateCreateRequest request);

    @GetMapping("/api/attribute-templates")
    ApiResponse<List<AttributeTemplateResponse>> listAttributeTemplates(
            @RequestParam(name = "categoryId", required = false) Long categoryId);

    @PostMapping("/api/products")
    ApiResponse<ProductResponse> createProduct(@RequestBody ProductCreateRequest request);

    @GetMapping("/api/products/{id}")
    ApiResponse<ProductResponse> detail(@PathVariable("id") Long id);

    @GetMapping("/api/products/page")
    ApiResponse<PageResult<ProductResponse>> page(
            @RequestParam(name = "page", defaultValue = "1") int page,
            @RequestParam(name = "size", defaultValue = "10") int size,
            @RequestParam(name = "keyword", required = false) String keyword,
            @RequestParam(name = "status", required = false) String status,
            @RequestParam(name = "categoryId", required = false) Long categoryId);

    @PutMapping("/api/products/{id}/on")
    ApiResponse<Boolean> onShelf(@PathVariable("id") Long id);

    @PutMapping("/api/products/{id}/off")
    ApiResponse<Void> offShelf(@PathVariable("id") Long id);

    @GetMapping("/internal/skus/{skuId}")
    ApiResponse<SkuResponse> getSku(@PathVariable("skuId") Long skuId);

    @PostMapping("/internal/skus/{skuId}/deduct")
    ApiResponse<Boolean> deductStock(@PathVariable("skuId") Long skuId,
                                     @RequestBody StockDeductRequest request);

    /** 按原扣减编号全量回补，重复请求返回成功。 */
    @PostMapping("/internal/skus/{skuId}/restore")
    ApiResponse<Boolean> restoreStock(@PathVariable("skuId") Long skuId,
                                      @RequestBody StockRestoreRequest request);
}
