package com.xingyun.training.product.client.facade;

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
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;

/**
 * <p> @description 商品服务对外 Facade：类目 / 属性 / 商品 / 内部 SKU 的 HTTP+Feign 契约。
 * <p> 契约约定（D16/D19）：全部接口 POST + JSON body，不用 GET/PUT，不使用路径变量；
 * <p> 该接口同时是 W3 支付域调用商品服务的唯一入口，字段冻结后变更需走评审。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@FeignClient(name = "product-service", contextId = "productFacade")
public interface ProductFacade {

    /**
     * 新增类目。
     */
    @PostMapping("/api/categories/create")
    ApiResponse<CategoryResponse> createCategory(@RequestBody CategoryCreateRequest request);

    /**
     * 修改类目；parentId 非 null 时触发防成环校验。
     */
    @PostMapping("/api/categories/update")
    ApiResponse<CategoryResponse> updateCategory(@RequestBody CategoryUpdateRequest request);

    /**
     * 类目树：一次查询 + O(N) 内存组装。
     */
    @PostMapping("/api/categories/tree")
    ApiResponse<List<CategoryResponse>> categoryTree();

    /**
     * 覆盖保存类目属性：请求体即最终集合，未出现的属性即解绑。
     */
    @PostMapping("/api/categories/attributes/save")
    ApiResponse<List<CategoryAttributeResponse>> saveCategoryAttributes(
            @RequestBody CategoryAttributesSaveRequest request);

    /**
     * 查询类目已挂载属性。
     */
    @PostMapping("/api/categories/attributes/list")
    ApiResponse<List<CategoryAttributeResponse>> listCategoryAttributes(
            @RequestBody CategoryAttributesListRequest request);

    /**
     * 新增属性（属性池）。
     */
    @PostMapping("/api/attribute-templates/create")
    ApiResponse<AttributeTemplateResponse> createAttributeTemplate(
            @RequestBody AttributeTemplateCreateRequest request);

    /**
     * 属性池列表。
     */
    @PostMapping("/api/attribute-templates/list")
    ApiResponse<List<AttributeTemplateResponse>> listAttributeTemplates(
            @RequestBody AttributeTemplateListRequest request);

    /**
     * 发布商品（SPU + SKU），落库状态 DRAFT。
     */
    @PostMapping("/api/products/create")
    ApiResponse<ProductResponse> createProduct(@RequestBody ProductCreateRequest request);

    /**
     * 商品详情。
     */
    @PostMapping("/api/products/detail")
    ApiResponse<ProductResponse> detail(@RequestBody ProductIdRequest request);

    /**
     * 商品分页。
     */
    @PostMapping("/api/products/page")
    ApiResponse<PageResult<ProductResponse>> page(@RequestBody ProductPageRequest request);

    /**
     * 上架：复检类目、必填属性与可用 SKU。
     */
    @PostMapping("/api/products/on")
    ApiResponse<Void> onShelf(@RequestBody ProductIdRequest request);

    /**
     * 下架。
     */
    @PostMapping("/api/products/off")
    ApiResponse<Void> offShelf(@RequestBody ProductIdRequest request);

    /**
     * 内部 SKU 查询（供 W3 支付域）。
     */
    @PostMapping("/internal/skus/detail")
    ApiResponse<SkuResponse> getSku(@RequestBody SkuDetailRequest request);

    /**
     * 内部扣库存（条件更新，供 W3 支付域）。
     */
    @PostMapping("/internal/skus/deduct")
    ApiResponse<Boolean> deductStock(@RequestBody StockDeductRequest request);
}
