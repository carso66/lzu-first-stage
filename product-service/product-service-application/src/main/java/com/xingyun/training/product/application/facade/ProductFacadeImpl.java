package com.xingyun.training.product.application.facade;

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
import com.xingyun.training.product.common.domain.dto.PageResult;
import com.xingyun.training.product.common.domain.response.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * <p> @description Facade 实现，暴露 HTTP/Feign 契约。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@RestController
public class ProductFacadeImpl implements ProductFacade {

    private static final String TODO = "TODO: W2 实现商品域";

    @Override
    public ApiResponse<CategoryResponse> createCategory(@Valid @RequestBody CategoryCreateRequest request) {
        throw new UnsupportedOperationException(TODO + " - 新增类目");
    }

    @Override
    public ApiResponse<CategoryResponse> updateCategory(@PathVariable("id") Long id,
                                                        @RequestBody CategoryUpdateRequest request) {
        throw new UnsupportedOperationException(TODO + " - 修改类目");
    }

    @Override
    public ApiResponse<List<CategoryResponse>> categoryTree() {
        throw new UnsupportedOperationException(TODO + " - 类目树");
    }

    @Override
    public ApiResponse<AttributeTemplateResponse> createAttributeTemplate(
            @Valid @RequestBody AttributeTemplateCreateRequest request) {
        throw new UnsupportedOperationException(TODO + " - 新增属性模板");
    }

    @Override
    public ApiResponse<List<AttributeTemplateResponse>> listAttributeTemplates(
            @RequestParam(name = "categoryId", required = false) Long categoryId) {
        throw new UnsupportedOperationException(TODO + " - 属性模板列表");
    }

    @Override
    public ApiResponse<ProductResponse> createProduct(@Valid @RequestBody ProductCreateRequest request) {
        throw new UnsupportedOperationException(TODO + " - 发布商品");
    }

    @Override
    public ApiResponse<ProductResponse> detail(@PathVariable("id") Long id) {
        throw new UnsupportedOperationException(TODO + " - 商品详情");
    }

    @Override
    public ApiResponse<PageResult<ProductResponse>> page(
            @RequestParam(name = "page", defaultValue = "1") int page,
            @RequestParam(name = "size", defaultValue = "10") int size,
            @RequestParam(name = "keyword", required = false) String keyword,
            @RequestParam(name = "status", required = false) String status,
            @RequestParam(name = "categoryId", required = false) Long categoryId) {
        throw new UnsupportedOperationException(TODO + " - 商品分页");
    }

    @Override
    public ApiResponse<Void> onShelf(@PathVariable("id") Long id) {
        throw new UnsupportedOperationException(TODO + " - 上架");
    }

    @Override
    public ApiResponse<Void> offShelf(@PathVariable("id") Long id) {
        throw new UnsupportedOperationException(TODO + " - 下架");
    }

    @Override
    public ApiResponse<SkuResponse> getSku(@PathVariable("skuId") Long skuId) {
        throw new UnsupportedOperationException(TODO + " - 内部 SKU 查询");
    }

    @Override
    public ApiResponse<Boolean> deductStock(@PathVariable("skuId") Long skuId,
                                            @Valid @RequestBody StockDeductRequest request) {
        throw new UnsupportedOperationException(TODO + " - 扣库存");
    }
}