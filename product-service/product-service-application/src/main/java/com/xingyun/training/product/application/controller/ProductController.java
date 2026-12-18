package com.xingyun.training.product.application.controller;

import com.xingyun.training.product.client.facade.ProductFacade;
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
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class ProductController {
    private final ProductFacade facade;

    public ProductController(ProductFacade facade) {
        this.facade = facade;
    }

    @PostMapping("/api/categories")
    public ApiResponse<CategoryResponse> createCategory(@Valid @RequestBody CategoryCreateRequest request) {
        return facade.createCategory(request);
    }

    @PutMapping("/api/categories/{id}")
    public ApiResponse<CategoryResponse> updateCategory(@PathVariable Long id,
                                                         @RequestBody CategoryUpdateRequest request) {
        return facade.updateCategory(id, request);
    }

    @GetMapping("/api/categories/tree")
    public ApiResponse<List<CategoryResponse>> categoryTree() {
        return facade.categoryTree();
    }

    @PostMapping("/api/attribute-templates")
    public ApiResponse<AttributeTemplateResponse> createAttributeTemplate(
            @Valid @RequestBody AttributeTemplateCreateRequest request) {
        return facade.createAttributeTemplate(request);
    }

    @GetMapping("/api/attribute-templates")
    public ApiResponse<List<AttributeTemplateResponse>> listAttributeTemplates(
            @RequestParam(name = "categoryId", required = false) Long categoryId) {
        return facade.listAttributeTemplates(categoryId);
    }

    @PostMapping("/api/products")
    public ApiResponse<ProductResponse> createProduct(@Valid @RequestBody ProductCreateRequest request) {
        return facade.createProduct(request);
    }

    @GetMapping("/api/products/{id}")
    public ApiResponse<ProductResponse> detail(@PathVariable Long id) {
        return facade.detail(id);
    }

    @GetMapping("/api/products/page")
    public ApiResponse<PageResult<ProductResponse>> page(
            @RequestParam(name = "page", defaultValue = "1") int page,
            @RequestParam(name = "size", defaultValue = "10") int size,
            @RequestParam(name = "keyword", required = false) String keyword,
            @RequestParam(name = "status", required = false) String status,
            @RequestParam(name = "categoryId", required = false) Long categoryId) {
        return facade.page(page, size, keyword, status, categoryId);
    }

    @PutMapping("/api/products/{id}/on")
    public ApiResponse<Void> onShelf(@PathVariable Long id) {
        return facade.onShelf(id);
    }

    @PutMapping("/api/products/{id}/off")
    public ApiResponse<Void> offShelf(@PathVariable Long id) {
        return facade.offShelf(id);
    }

    @GetMapping("/internal/skus/{skuId}")
    public ApiResponse<SkuResponse> getSku(@PathVariable Long skuId) {
        return facade.getSku(skuId);
    }

    @PostMapping("/internal/skus/{skuId}/deduct")
    public ApiResponse<Boolean> deductStock(@PathVariable Long skuId,
                                             @Valid @RequestBody StockDeductRequest request) {
        return facade.deductStock(skuId, request);
    }
}
