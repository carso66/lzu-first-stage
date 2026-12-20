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
import com.xingyun.training.product.common.api.ApiResponse;
import com.xingyun.training.product.common.api.PageResult;
import com.xingyun.training.product.application.facade.query.CategoryQueryFacade;
import com.xingyun.training.product.application.facade.cmd.AttributeTemplateCmdFacade;
import com.xingyun.training.product.application.facade.query.AttributeTemplateQueryFacade;
import com.xingyun.training.product.application.facade.cmd.ProductCmdFacade;
import com.xingyun.training.product.application.facade.query.ProductQueryFacade;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.stereotype.Service;
import com.xingyun.training.product.application.facade.cmd.CategoryCmdFacade;


import java.util.List;

/**
 * <p> @description Facade 实现，暴露 HTTP/Feign 契约。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Service
public class ProductFacadeImpl implements ProductFacade {

    private static final String TODO = "TODO: W2 实现商品域";

    /** 类目写操作入口，负责执行新增、修改等用例 */
    private final CategoryCmdFacade categoryCmdFacade;

    /** 类目查询用例入喉 */
    private final CategoryQueryFacade categoryQueryFacade;

    /** 属性模板写用例，权限与事务仍由 Cmd 统一处理。 */
    private final AttributeTemplateCmdFacade attributeTemplateCmdFacade;

    /** 属性模板只读用例，不在对外门面重新访问仓储。 */
    private final AttributeTemplateQueryFacade attributeTemplateQueryFacade;

    /** 商品写用例统一承担权限、真实卖家校验和聚合事务。 */
    private final ProductCmdFacade productCmdFacade;

    /** 商品只读用例返回包含全部规格的完整详情。 */
    private final ProductQueryFacade productQueryFacade;

    /** 通过构造方法注入各聚合的读写用例，门面只负责薄转发。 */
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
     * 将创建类目请求转交给写操作组件，并包装同一响应
     */
    @Override
    public ApiResponse<CategoryResponse> createCategory(CategoryCreateRequest request) {

        // 真正的业务编排交给 Cmd，当前门面不重复校验和保存
        CategoryResponse response = categoryCmdFacade.create(request);

        // 将业务数据包装成统一的成功响应
        return ApiResponse.success(response);
    }

    /** 转交已经实现的修改用例，不在对外门面重复业务规则或另开事务。 */
    @Override
    public ApiResponse<CategoryResponse> updateCategory(Long id, CategoryUpdateRequest request) {
        return ApiResponse.success(categoryCmdFacade.update(id, request));
    }

    @Override
    public ApiResponse<List<CategoryResponse>> categoryTree() {

        // 查询组件负责读取数据、组装树和排序，门面不负责重复实现
        List<CategoryResponse> tree = categoryQueryFacade.tree();

        // 即使没有数据，也返回成功响应，其中 data 为空列表
        return ApiResponse.success(tree);
    }

    /** 转交模板创建用例并包装响应，不把本实现注册成 HTTP Controller。 */
    @Override
    public ApiResponse<AttributeTemplateResponse> createAttributeTemplate(
            AttributeTemplateCreateRequest request) {
        return ApiResponse.success(attributeTemplateCmdFacade.create(request));
    }

    /** 转交模板列表查询；无数据仍成功返回空列表。 */
    @Override
    public ApiResponse<List<AttributeTemplateResponse>> listAttributeTemplates(Long categoryId) {
        return ApiResponse.success(attributeTemplateQueryFacade.list(categoryId));
    }

    /** 只转交发布用例并包装响应，不在门面重复事务或业务规则。 */
    @Override
    public ApiResponse<ProductResponse> createProduct(ProductCreateRequest request) {
        return ApiResponse.success(productCmdFacade.create(request));
    }

    /** 详情复用既有 Query，不重新检查卖家发布资格。 */
    @Override
    public ApiResponse<ProductResponse> detail(Long id) {
        return ApiResponse.success(productQueryFacade.detail(id));
    }

    @Override
    public ApiResponse<PageResult<ProductResponse>> page(
            @RequestParam(name = "page", defaultValue = "1") int page,
            @RequestParam(name = "size", defaultValue = "10") int size,
            @RequestParam(name = "keyword", required = false) String keyword,
            @RequestParam(name = "status", required = false) String status) {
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
