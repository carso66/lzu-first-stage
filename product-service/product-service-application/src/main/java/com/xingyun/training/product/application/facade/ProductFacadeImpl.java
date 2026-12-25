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
import com.xingyun.training.product.client.request.StockRestoreRequest;
import com.xingyun.training.product.client.response.AttributeTemplateResponse;
import com.xingyun.training.product.client.response.CategoryResponse;
import com.xingyun.training.product.client.response.ProductResponse;
import com.xingyun.training.product.client.response.SkuResponse;
import com.xingyun.training.product.common.api.ApiResponse;
import com.xingyun.training.product.common.api.PageResult;
import org.springframework.stereotype.Service;

import java.util.List;

/** 实现客户端契约，写操作交给命令门面，读操作交给查询门面。 */
@Service
public class ProductFacadeImpl implements ProductFacade {

    private final CategoryCmdFacade categoryCmd;
    private final CategoryQueryFacade categoryQuery;
    private final AttributeTemplateCmdFacade templateCmd;
    private final AttributeTemplateQueryFacade templateQuery;
    private final ProductCmdFacade productCmd;
    private final ProductQueryFacade productQuery;

    public ProductFacadeImpl(CategoryCmdFacade categoryCmd, CategoryQueryFacade categoryQuery,
                             AttributeTemplateCmdFacade templateCmd, AttributeTemplateQueryFacade templateQuery,
                             ProductCmdFacade productCmd, ProductQueryFacade productQuery) {
        this.categoryCmd = categoryCmd;
        this.categoryQuery = categoryQuery;
        this.templateCmd = templateCmd;
        this.templateQuery = templateQuery;
        this.productCmd = productCmd;
        this.productQuery = productQuery;
    }

    @Override
    public ApiResponse<CategoryResponse> createCategory(CategoryCreateRequest request) {
        return ApiResponse.success(categoryCmd.createCategory(request));
    }

    @Override
    public ApiResponse<CategoryResponse> updateCategory(Long id, CategoryUpdateRequest request) {
        return ApiResponse.success(categoryCmd.updateCategory(id, request));
    }

    @Override
    public ApiResponse<List<CategoryResponse>> categoryTree() {
        return ApiResponse.success(categoryQuery.categoryTree());
    }

    @Override
    public ApiResponse<AttributeTemplateResponse> createAttributeTemplate(AttributeTemplateCreateRequest request) {
        return ApiResponse.success(templateCmd.createAttributeTemplate(request));
    }

    @Override
    public ApiResponse<List<AttributeTemplateResponse>> listAttributeTemplates(Long categoryId) {
        return ApiResponse.success(templateQuery.listAttributeTemplates(categoryId));
    }

    @Override
    public ApiResponse<ProductResponse> createProduct(ProductCreateRequest request) {
        return ApiResponse.success(productCmd.publish(request));
    }

    @Override
    public ApiResponse<ProductResponse> detail(Long id) {
        return ApiResponse.success(productQuery.detail(id));
    }

    @Override
    public ApiResponse<PageResult<ProductResponse>> page(int page, int size, String keyword,
                                                         String status, Long categoryId) {
        return ApiResponse.success(productQuery.page(page, size, keyword, status, categoryId));
    }

    @Override
    public ApiResponse<Boolean> onShelf(Long id) {
        productCmd.onShelf(id);
        return ApiResponse.success(true);
    }

    @Override
    public ApiResponse<Void> offShelf(Long id) {
        productCmd.offShelf(id);
        return ApiResponse.success();
    }

    @Override
    public ApiResponse<SkuResponse> getSku(Long skuId) {
        return ApiResponse.success(productQuery.getSku(skuId));
    }

    @Override
    public ApiResponse<Boolean> deductStock(Long skuId, StockDeductRequest request) {
        return ApiResponse.success(productCmd.deductStock(skuId, request));
    }

    @Override
    public ApiResponse<Boolean> restoreStock(Long skuId, StockRestoreRequest request) {
        return ApiResponse.success(productCmd.restoreStock(skuId, request));
    }
}
