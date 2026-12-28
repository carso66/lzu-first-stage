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
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/** 将商品服务接口分发给对应的写入或查询用例。 */
@Service
@RequiredArgsConstructor
public class ProductFacadeImpl implements ProductFacade {
    private final CategoryCmdFacade categoryCommands;
    private final CategoryQueryFacade categoryQueries;
    private final AttributeTemplateCmdFacade templateCommands;
    private final AttributeTemplateQueryFacade templateQueries;
    private final ProductCmdFacade productCommands;
    private final ProductQueryFacade productQueries;

    @Override
    public ApiResponse<CategoryResponse> createCategory(CategoryCreateRequest request) {
        return ApiResponse.success(categoryCommands.create(request));
    }

    @Override
    public ApiResponse<CategoryResponse> updateCategory(Long id, CategoryUpdateRequest request) {
        return ApiResponse.success(categoryCommands.update(id, request));
    }

    @Override
    public ApiResponse<List<CategoryResponse>> categoryTree() {
        return ApiResponse.success(categoryQueries.tree());
    }

    @Override
    public ApiResponse<AttributeTemplateResponse> createAttributeTemplate(AttributeTemplateCreateRequest request) {
        return ApiResponse.success(templateCommands.create(request));
    }

    @Override
    public ApiResponse<List<AttributeTemplateResponse>> listAttributeTemplates(Long categoryId) {
        return ApiResponse.success(templateQueries.list(categoryId));
    }

    @Override
    public ApiResponse<ProductResponse> createProduct(ProductCreateRequest request) {
        return ApiResponse.success(productCommands.publish(request));
    }

    @Override
    public ApiResponse<ProductResponse> detail(Long id) {
        return ApiResponse.success(productQueries.detail(id));
    }

    @Override
    public ApiResponse<PageResult<ProductResponse>> page(int page, int size, String keyword,
                                                        String status, Long categoryId) {
        return ApiResponse.success(productQueries.page(page, size, keyword, status, categoryId));
    }

    @Override
    public ApiResponse<Void> onShelf(Long id) {
        productCommands.onShelf(id);
        return ApiResponse.success();
    }

    @Override
    public ApiResponse<Void> offShelf(Long id) {
        productCommands.offShelf(id);
        return ApiResponse.success();
    }

    @Override
    public ApiResponse<SkuResponse> getSku(Long skuId) {
        return ApiResponse.success(productQueries.getSku(skuId));
    }

    @Override
    public ApiResponse<Boolean> deductStock(Long skuId, StockDeductRequest request) {
        return ApiResponse.success(productCommands.deductStock(skuId, request));
    }
}
