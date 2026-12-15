package com.xingyun.training.product.application.facade;

import com.xingyun.training.product.client.facade.ProductFacade;
import com.xingyun.training.product.client.request.AttributeTemplateCreateRequest;
import com.xingyun.training.product.client.request.AttributeTemplateListRequest;
import com.xingyun.training.product.client.request.CategoryAttributesListRequest;
import com.xingyun.training.product.client.request.CategoryAttributesSaveRequest;
import com.xingyun.training.product.client.request.CategoryCreateRequest;
import com.xingyun.training.product.client.request.CategoryUpdateRequest;
import com.xingyun.training.product.client.request.ProductCreateRequest;
import com.xingyun.training.product.client.request.ProductIdRequest;
import com.xingyun.training.product.client.request.ProductPageRequest;
import com.xingyun.training.product.client.request.SkuDetailRequest;
import com.xingyun.training.product.client.request.StockDeductRequest;
import com.xingyun.training.product.client.response.AttributeTemplateResponse;
import com.xingyun.training.product.client.response.CategoryAttributeResponse;
import com.xingyun.training.product.client.response.CategoryResponse;
import com.xingyun.training.product.client.response.ProductResponse;
import com.xingyun.training.product.client.response.SkuResponse;
import com.xingyun.training.product.common.domain.dto.PageResult;
import com.xingyun.training.product.common.domain.response.ApiResponse;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * <p> @description 商品 Facade 实现：仅 @Service，薄封装转发到 Cmd/Query Facade，
 * <p> 不加 @RestController（HTTP 入口由第 11 步的 Controller 承担）。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Service
public class ProductFacadeImpl implements ProductFacade {

    private static final String TODO = "TODO: W2 第 9-11 步实现";

    @Override
    public ApiResponse<CategoryResponse> createCategory(CategoryCreateRequest request) {
        throw new UnsupportedOperationException(TODO + " - 新增类目");
    }

    @Override
    public ApiResponse<CategoryResponse> updateCategory(CategoryUpdateRequest request) {
        throw new UnsupportedOperationException(TODO + " - 修改类目");
    }

    @Override
    public ApiResponse<List<CategoryResponse>> categoryTree() {
        throw new UnsupportedOperationException(TODO + " - 类目树");
    }

    @Override
    public ApiResponse<List<CategoryAttributeResponse>> saveCategoryAttributes(
            CategoryAttributesSaveRequest request) {
        throw new UnsupportedOperationException(TODO + " - 保存类目属性");
    }

    @Override
    public ApiResponse<List<CategoryAttributeResponse>> listCategoryAttributes(
            CategoryAttributesListRequest request) {
        throw new UnsupportedOperationException(TODO + " - 类目属性列表");
    }

    @Override
    public ApiResponse<AttributeTemplateResponse> createAttributeTemplate(
            AttributeTemplateCreateRequest request) {
        throw new UnsupportedOperationException(TODO + " - 新增属性");
    }

    @Override
    public ApiResponse<List<AttributeTemplateResponse>> listAttributeTemplates(
            AttributeTemplateListRequest request) {
        throw new UnsupportedOperationException(TODO + " - 属性池列表");
    }

    @Override
    public ApiResponse<ProductResponse> createProduct(ProductCreateRequest request) {
        throw new UnsupportedOperationException(TODO + " - 发布商品");
    }

    @Override
    public ApiResponse<ProductResponse> detail(ProductIdRequest request) {
        throw new UnsupportedOperationException(TODO + " - 商品详情");
    }

    @Override
    public ApiResponse<PageResult<ProductResponse>> page(ProductPageRequest request) {
        throw new UnsupportedOperationException(TODO + " - 商品分页");
    }

    @Override
    public ApiResponse<Void> onShelf(ProductIdRequest request) {
        throw new UnsupportedOperationException(TODO + " - 上架");
    }

    @Override
    public ApiResponse<Void> offShelf(ProductIdRequest request) {
        throw new UnsupportedOperationException(TODO + " - 下架");
    }

    @Override
    public ApiResponse<SkuResponse> getSku(SkuDetailRequest request) {
        throw new UnsupportedOperationException(TODO + " - 内部 SKU 查询");
    }

    @Override
    public ApiResponse<Boolean> deductStock(StockDeductRequest request) {
        throw new UnsupportedOperationException(TODO + " - 扣库存");
    }
}
