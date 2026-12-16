package com.xingyun.training.product.application.facade;

import com.xingyun.training.product.application.facade.cmd.AttributeTemplateCmdFacade;
import com.xingyun.training.product.application.facade.cmd.CategoryCmdFacade;
import com.xingyun.training.product.application.facade.cmd.ProductCmdFacade;
import com.xingyun.training.product.application.facade.query.AttributeTemplateQueryFacade;
import com.xingyun.training.product.application.facade.query.CategoryQueryFacade;
import com.xingyun.training.product.application.facade.query.ProductQueryFacade;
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
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * <p> @description 商品 Facade 实现：仅做编排与响应包装，HTTP 入口在 Controller。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Service
public class ProductFacadeImpl implements ProductFacade {

    private final CategoryCmdFacade categoryCmdFacade;
    private final CategoryQueryFacade categoryQueryFacade;
    private final AttributeTemplateCmdFacade attributeTemplateCmdFacade;
    private final AttributeTemplateQueryFacade attributeTemplateQueryFacade;
    private final ProductCmdFacade productCmdFacade;
    private final ProductQueryFacade productQueryFacade;

    public ProductFacadeImpl(CategoryCmdFacade categoryCmdFacade,
                             CategoryQueryFacade categoryQueryFacade,
                             AttributeTemplateCmdFacade attributeTemplateCmdFacade,
                             AttributeTemplateQueryFacade attributeTemplateQueryFacade,
                             ProductCmdFacade productCmdFacade,
                             ProductQueryFacade productQueryFacade) {
        this.categoryCmdFacade = categoryCmdFacade;
        this.categoryQueryFacade = categoryQueryFacade;
        this.attributeTemplateCmdFacade = attributeTemplateCmdFacade;
        this.attributeTemplateQueryFacade = attributeTemplateQueryFacade;
        this.productCmdFacade = productCmdFacade;
        this.productQueryFacade = productQueryFacade;
    }

    @Override
    public ApiResponse<CategoryResponse> createCategory(CategoryCreateRequest request) {
        return ApiResponse.success(categoryCmdFacade.create(request));
    }

    @Override
    public ApiResponse<CategoryResponse> updateCategory(Long id, CategoryUpdateRequest request) {
        return ApiResponse.success(categoryCmdFacade.update(id, request));
    }

    @Override
    public ApiResponse<List<CategoryResponse>> categoryTree() {
        return ApiResponse.success(categoryQueryFacade.tree());
    }

    @Override
    public ApiResponse<AttributeTemplateResponse> createAttributeTemplate(AttributeTemplateCreateRequest request) {
        return ApiResponse.success(attributeTemplateCmdFacade.create(request));
    }

    @Override
    public ApiResponse<List<AttributeTemplateResponse>> listAttributeTemplates(Long categoryId) {
        return ApiResponse.success(attributeTemplateQueryFacade.list(categoryId));
    }

    @Override
    public ApiResponse<ProductResponse> createProduct(ProductCreateRequest request) {
        return ApiResponse.success(productCmdFacade.create(request));
    }

    @Override
    public ApiResponse<ProductResponse> detail(Long id) {
        return ApiResponse.success(productQueryFacade.detail(id));
    }

    @Override
    public ApiResponse<PageResult<ProductResponse>> page(int page, int size, String keyword,
                                                         String status, Long categoryId) {
        return ApiResponse.success(productQueryFacade.page(page, size, keyword, status, categoryId));
    }

    @Override
    public ApiResponse<Void> onShelf(Long id) {
        productCmdFacade.onShelf(id);
        return ApiResponse.success();
    }

    @Override
    public ApiResponse<Void> offShelf(Long id) {
        productCmdFacade.offShelf(id);
        return ApiResponse.success();
    }

    @Override
    public ApiResponse<SkuResponse> getSku(Long skuId) {
        return ApiResponse.success(productQueryFacade.getSku(skuId));
    }

    @Override
    public ApiResponse<Boolean> deductStock(Long skuId, StockDeductRequest request) {
        return ApiResponse.success(productCmdFacade.deductStock(skuId, request.getQuantity()));
    }
}
