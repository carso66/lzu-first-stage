package com.xingyun.training.product.application.facade;

import com.xingyun.training.product.application.facade.cmd.AttributeTemplateCmdFacade;
import com.xingyun.training.product.application.facade.cmd.CategoryCmdFacade;
import com.xingyun.training.product.application.facade.cmd.ProductCmdFacade;
import com.xingyun.training.product.application.facade.query.AttributeTemplateQueryFacade;
import com.xingyun.training.product.application.facade.query.CategoryQueryFacade;
import com.xingyun.training.product.application.facade.query.ProductQueryFacade;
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
import com.xingyun.training.product.common.util.ResponseUtil;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * <p> @description 商品 Facade 实现：**只 @Service 不加 @RestController**（HTTP 入口在 Controller），
 * <p> 每个方法只做「路由到 Cmd/Query + ApiResponse 包装」，零业务逻辑（§三.1）。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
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

    /**
     * 新增类目。
     */
    @Override
    public ApiResponse<CategoryResponse> createCategory(CategoryCreateRequest request) {
        return ResponseUtil.success(categoryCmdFacade.create(request));
    }

    /**
     * 修改类目。
     */
    @Override
    public ApiResponse<CategoryResponse> updateCategory(CategoryUpdateRequest request) {
        return ResponseUtil.success(categoryCmdFacade.update(request));
    }

    /**
     * 类目树。
     */
    @Override
    public ApiResponse<List<CategoryResponse>> categoryTree() {
        return ResponseUtil.success(categoryQueryFacade.tree());
    }

    /**
     * 覆盖保存类目属性。
     */
    @Override
    public ApiResponse<List<CategoryAttributeResponse>> saveCategoryAttributes(
            CategoryAttributesSaveRequest request) {
        return ResponseUtil.success(categoryCmdFacade.saveAttributes(request));
    }

    /**
     * 查询类目已挂载属性。
     */
    @Override
    public ApiResponse<List<CategoryAttributeResponse>> listCategoryAttributes(
            CategoryAttributesListRequest request) {
        return ResponseUtil.success(categoryQueryFacade.listAttributes(request));
    }

    /**
     * 新增属性。
     */
    @Override
    public ApiResponse<AttributeTemplateResponse> createAttributeTemplate(
            AttributeTemplateCreateRequest request) {
        return ResponseUtil.success(attributeTemplateCmdFacade.create(request));
    }

    /**
     * 属性池列表。
     */
    @Override
    public ApiResponse<List<AttributeTemplateResponse>> listAttributeTemplates(
            AttributeTemplateListRequest request) {
        return ResponseUtil.success(attributeTemplateQueryFacade.list(request));
    }

    /**
     * 发布商品。
     */
    @Override
    public ApiResponse<ProductResponse> createProduct(ProductCreateRequest request) {
        return ResponseUtil.success(productCmdFacade.create(request));
    }

    /**
     * 商品详情。
     */
    @Override
    public ApiResponse<ProductResponse> detail(ProductIdRequest request) {
        return ResponseUtil.success(productQueryFacade.detail(request));
    }

    /**
     * 商品分页。
     */
    @Override
    public ApiResponse<PageResult<ProductResponse>> page(ProductPageRequest request) {
        return ResponseUtil.success(productQueryFacade.page(request));
    }

    /**
     * 上架。
     */
    @Override
    public ApiResponse<Void> onShelf(ProductIdRequest request) {
        productCmdFacade.onShelf(request);
        return ResponseUtil.success();
    }

    /**
     * 下架。
     */
    @Override
    public ApiResponse<Void> offShelf(ProductIdRequest request) {
        productCmdFacade.offShelf(request);
        return ResponseUtil.success();
    }

    /**
     * 内部 SKU 查询。
     */
    @Override
    public ApiResponse<SkuResponse> getSku(SkuDetailRequest request) {
        return ResponseUtil.success(productQueryFacade.skuDetail(request));
    }

    /**
     * 内部扣库存。
     */
    @Override
    public ApiResponse<Boolean> deductStock(StockDeductRequest request) {
        return ResponseUtil.success(productCmdFacade.deductStock(request));
    }
}
