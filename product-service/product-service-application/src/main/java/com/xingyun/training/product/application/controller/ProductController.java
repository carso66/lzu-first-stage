package com.xingyun.training.product.application.controller;

import com.xingyun.training.product.application.converter.ProductRequestConverter;
import com.xingyun.training.product.application.converter.ProductVOConverter;
import com.xingyun.training.product.application.domain.request.AttributeTemplateCreateRequestVO;
import com.xingyun.training.product.application.domain.request.CategoryCreateRequestVO;
import com.xingyun.training.product.application.domain.request.CategoryUpdateRequestVO;
import com.xingyun.training.product.application.domain.request.ProductCreateRequestVO;
import com.xingyun.training.product.application.domain.request.StockDeductRequestVO;
import com.xingyun.training.product.application.domain.request.StockRestoreRequestVO;
import com.xingyun.training.product.application.domain.response.AttributeTemplateResponseVO;
import com.xingyun.training.product.application.domain.response.CategoryResponseVO;
import com.xingyun.training.product.application.domain.response.ProductResponseVO;
import com.xingyun.training.product.application.domain.response.SkuResponseVO;
import com.xingyun.training.product.client.facade.ProductFacade;
import com.xingyun.training.product.common.api.ApiResponse;
import com.xingyun.training.product.common.api.PageResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.tags.Tag;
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
@Tag(name = "商品服务")
@SecurityScheme(name = "bearerAuth", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
@SecurityRequirement(name = "bearerAuth")
public class ProductController {

    private static final ProductRequestConverter REQUEST = ProductRequestConverter.INSTANCE;
    private static final ProductVOConverter RESPONSE = ProductVOConverter.INSTANCE;
    private final ProductFacade facade;

    public ProductController(ProductFacade facade) {
        this.facade = facade;
    }

    @Operation(summary = "新增类目，顶级类目的 parentId 为 0")
    @PostMapping("/api/categories")
    public ApiResponse<CategoryResponseVO> createCategory(@Valid @RequestBody CategoryCreateRequestVO vo) {
        return ApiResponse.success(RESPONSE.toVO(facade.createCategory(REQUEST.toRequest(vo)).getData()));
    }

    @Operation(summary = "修改类目，未传的字段保持原值")
    @PutMapping("/api/categories/{id}")
    public ApiResponse<CategoryResponseVO> updateCategory(@PathVariable("id") Long id,
                                                          @Valid @RequestBody CategoryUpdateRequestVO vo) {
        return ApiResponse.success(RESPONSE.toVO(facade.updateCategory(id, REQUEST.toRequest(vo)).getData()));
    }

    @Operation(summary = "查询完整类目树")
    @GetMapping("/api/categories/tree")
    public ApiResponse<List<CategoryResponseVO>> categoryTree() {
        return ApiResponse.success(RESPONSE.toTree(facade.categoryTree().getData()));
    }

    @Operation(summary = "为类目新增属性模板")
    @PostMapping("/api/attribute-templates")
    public ApiResponse<AttributeTemplateResponseVO> createAttributeTemplate(
            @Valid @RequestBody AttributeTemplateCreateRequestVO vo) {
        return ApiResponse.success(RESPONSE.toVO(facade.createAttributeTemplate(REQUEST.toRequest(vo)).getData()));
    }

    @Operation(summary = "查询全部或指定类目的模板")
    @GetMapping("/api/attribute-templates")
    public ApiResponse<List<AttributeTemplateResponseVO>> listAttributeTemplates(
            @RequestParam(name = "categoryId", required = false) Long categoryId) {
        return ApiResponse.success(RESPONSE.toTemplates(facade.listAttributeTemplates(categoryId).getData()));
    }

    @Operation(summary = "发布为草稿", description = "attributes 按属性名填写，SKU 的 price 为整数分。")
    @PostMapping("/api/products")
    public ApiResponse<ProductResponseVO> createProduct(@Valid @RequestBody ProductCreateRequestVO vo) {
        return ApiResponse.success(RESPONSE.toVO(facade.createProduct(REQUEST.toRequest(vo)).getData()));
    }

    @Operation(summary = "查询商品详情及所有规格")
    @GetMapping("/api/products/{id}")
    public ApiResponse<ProductResponseVO> detail(@PathVariable("id") Long id) {
        return ApiResponse.success(RESPONSE.toVO(facade.detail(id).getData()));
    }

    @Operation(summary = "商品分页", description = "按关键词、类目及 DRAFT、ON、OFF 状态筛选。")
    @GetMapping("/api/products/page")
    public ApiResponse<PageResult<ProductResponseVO>> page(
            @RequestParam(name = "page", defaultValue = "1") int page,
            @RequestParam(name = "size", defaultValue = "10") int size,
            @RequestParam(name = "keyword", required = false) String keyword,
            @RequestParam(name = "status", required = false) String status,
            @RequestParam(name = "categoryId", required = false) Long categoryId) {
        var result = facade.page(page, size, keyword, status, categoryId);
        return ApiResponse.success(RESPONSE.toPage(result.getData()));
    }

    @Operation(summary = "上架自己的商品")
    @PutMapping("/api/products/{id}/on")
    public ApiResponse<Boolean> onShelf(@PathVariable("id") Long id) {
        return facade.onShelf(id);
    }

    @Operation(summary = "下架自己的商品")
    @PutMapping("/api/products/{id}/off")
    public ApiResponse<Void> offShelf(@PathVariable("id") Long id) {
        return facade.offShelf(id);
    }

    @Operation(summary = "查询 SKU 实时信息", description = "id 为规格编号，price 单位为分，status 为规格启停状态。")
    @GetMapping("/internal/skus/{skuId}")
    public ApiResponse<SkuResponseVO> getSku(@PathVariable("skuId") Long skuId) {
        return ApiResponse.success(RESPONSE.toVO(facade.getSku(skuId).getData()));
    }

    @Operation(summary = "扣减 SKU 库存", description = "quantity 为正整数。4201 表示规格不存在，4202 表示库存不足或不可售。")
    @PostMapping("/internal/skus/{skuId}/deduct")
    public ApiResponse<Boolean> deductStock(@PathVariable("skuId") Long skuId,
                                           @Valid @RequestBody StockDeductRequestVO vo) {
        return facade.deductStock(skuId, REQUEST.toRequest(vo));
    }

    @Operation(summary = "按原扣减编号全量回补库存", description = "不要求商品上架。重复同内容回补仅增加一次库存。")
    @PostMapping("/internal/skus/{skuId}/restore")
    public ApiResponse<Boolean> restoreStock(@PathVariable("skuId") Long skuId,
                                            @Valid @RequestBody StockRestoreRequestVO vo) {
        return facade.restoreStock(skuId, REQUEST.toRequest(vo));
    }
}
