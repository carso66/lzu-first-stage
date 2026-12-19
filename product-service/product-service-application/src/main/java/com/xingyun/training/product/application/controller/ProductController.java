package com.xingyun.training.product.application.controller;

import com.xingyun.training.product.application.converter.ProductRequestConverter;
import com.xingyun.training.product.application.converter.ProductVOConverter;
import com.xingyun.training.product.application.domain.request.product.ProductCreateRequestVO;
import com.xingyun.training.product.application.domain.response.product.ProductVO;
import com.xingyun.training.product.client.facade.ProductFacade;
import com.xingyun.training.product.client.response.ProductResponse;
import com.xingyun.training.product.common.api.ApiResponse;
import com.xingyun.training.product.common.api.PageResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * <p> @description 商品 HTTP 控制器。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@Tag(name = "商品接口", description = "商品发布、详情、分页与上下架")
@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductFacade productFacade;

    public ProductController(ProductFacade productFacade) {
        this.productFacade = productFacade;
    }

    /** 发布商品。 */
    @Operation(summary = "发布商品", description = "校验卖家、类目、必填属性与 SKU，发布为 DRAFT")
    @PostMapping
    public ApiResponse<ProductVO> create(@Valid @RequestBody ProductCreateRequestVO vo) {
        ApiResponse<ProductResponse> response = productFacade.createProduct(
                ProductRequestConverter.INSTANCE.toRequest(vo));
        return ApiResponse.success(ProductVOConverter.INSTANCE.toVO(response.getData()));
    }

    /** 商品详情。 */
    @Operation(summary = "查询商品详情", description = "返回 SPU 及全部 SKU")
    @GetMapping("/{id}")
    public ApiResponse<ProductVO> detail(@PathVariable("id") Long id) {
        ApiResponse<ProductResponse> response = productFacade.detail(id);
        return ApiResponse.success(ProductVOConverter.INSTANCE.toVO(response.getData()));
    }

    /** 商品分页。 */
    @Operation(summary = "分页查询商品", description = "支持 keyword/status/categoryId；page>=1，1<=size<=100")
    @GetMapping("/page")
    public ApiResponse<PageResult<ProductVO>> page(
            @RequestParam(name = "page", defaultValue = "1") int page,
            @RequestParam(name = "size", defaultValue = "10") int size,
            @RequestParam(name = "keyword", required = false) String keyword,
            @RequestParam(name = "status", required = false) String status,
            @RequestParam(name = "categoryId", required = false) Long categoryId) {
        ApiResponse<PageResult<ProductResponse>> response =
                productFacade.page(page, size, keyword, status, categoryId);
        PageResult<ProductResponse> data = response.getData();
        if (data == null) {
            return ApiResponse.success(null);
        }
        return ApiResponse.success(PageResult.of(
                data.getList().stream().map(ProductVOConverter.INSTANCE::toVO).toList(),
                data.getTotal(), data.getPage(), data.getSize()));
    }

    /** 上架。 */
    @Operation(summary = "上架商品", description = "复检类目、必填属性与可用 SKU 后置为 ON")
    @PutMapping("/{id}/on")
    public ApiResponse<Void> onShelf(@PathVariable("id") Long id) {
        return productFacade.onShelf(id);
    }

    /** 下架。 */
    @Operation(summary = "下架商品", description = "商品存在即置为 OFF")
    @PutMapping("/{id}/off")
    public ApiResponse<Void> offShelf(@PathVariable("id") Long id) {
        return productFacade.offShelf(id);
    }
}
