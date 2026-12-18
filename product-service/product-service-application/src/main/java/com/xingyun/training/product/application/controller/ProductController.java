package com.xingyun.training.product.application.controller;

import com.xingyun.training.product.client.facade.ProductFacade;
import com.xingyun.training.product.client.request.ProductCreateRequest;
import com.xingyun.training.product.client.response.ProductResponse;
import com.xingyun.training.product.common.domain.constants.ProductApiConstants;
import com.xingyun.training.product.common.domain.dto.PageResult;
import com.xingyun.training.product.common.domain.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * <p> @description 商品 HTTP 控制器。
 *
 * @author : 训练项目组
 * @date : 2026-12-18
 **/
@Tag(name = "商品接口", description = "商品发布、详情、分页与上下架")
@RestController
public class ProductController {

    private final ProductFacade productFacade;

    public ProductController(ProductFacade productFacade) {
        this.productFacade = productFacade;
    }

    /** 发布商品。 */
    @Operation(summary = "发布商品", description = "需携带 Bearer Token；卖家不存在或禁用返回 403，类目不存在返回 404")
    @PostMapping(ProductApiConstants.PRODUCT_BASE)
    public ApiResponse<ProductResponse> createProduct(@Valid @RequestBody ProductCreateRequest request) {
        return productFacade.createProduct(request);
    }

    /** 商品详情。 */
    @Operation(summary = "商品详情", description = "需携带 Bearer Token，按商品 ID 查询详情")
    @GetMapping(ProductApiConstants.PRODUCT_BASE + ProductApiConstants.PATH_DETAIL)
    public ApiResponse<ProductResponse> detail(
            @Parameter(description = "商品 ID", example = "1")
            @PathVariable(ProductApiConstants.VAR_ID) Long id) {
        return productFacade.detail(id);
    }

    /** 商品分页。 */
    @Operation(summary = "分页查询商品", description = "需携带 Bearer Token，按关键字/状态/类目分页查询")
    @GetMapping(ProductApiConstants.PRODUCT_PAGE)
    public ApiResponse<PageResult<ProductResponse>> page(
            @Parameter(description = "页码（从 1 开始）", example = "1")
            @RequestParam(name = "page", defaultValue = "1") int page,
            @Parameter(description = "每页条数", example = "10")
            @RequestParam(name = "size", defaultValue = "10") int size,
            @Parameter(description = "搜索关键字（商品名）")
            @RequestParam(name = "keyword", required = false) String keyword,
            @Parameter(description = "状态（DRAFT / ON / OFF）", example = "ON")
            @RequestParam(name = "status", required = false) String status,
            @Parameter(description = "类目 ID（可选）")
            @RequestParam(name = "categoryId", required = false) Long categoryId) {
        return productFacade.page(page, size, keyword, status, categoryId);
    }

    /** 上架。 */
    @Operation(summary = "上架商品", description = "需携带 Bearer Token，将商品置为上架状态")
    @PutMapping(ProductApiConstants.PRODUCT_BASE + ProductApiConstants.PATH_ON)
    public ApiResponse<Void> onShelf(
            @Parameter(description = "商品 ID", example = "1")
            @PathVariable(ProductApiConstants.VAR_ID) Long id) {
        return productFacade.onShelf(id);
    }

    /** 下架。 */
    @Operation(summary = "下架商品", description = "需携带 Bearer Token，将商品置为下架状态")
    @PutMapping(ProductApiConstants.PRODUCT_BASE + ProductApiConstants.PATH_OFF)
    public ApiResponse<Void> offShelf(
            @Parameter(description = "商品 ID", example = "1")
            @PathVariable(ProductApiConstants.VAR_ID) Long id) {
        return productFacade.offShelf(id);
    }
}
