package com.xingyun.training.product.application.controller;

import com.xingyun.training.product.application.converter.ProductRequestConverter;
import com.xingyun.training.product.application.converter.ProductVOConverter;
import com.xingyun.training.product.application.domain.request.product.ProductCreateRequestVO;
import com.xingyun.training.product.application.domain.response.product.ProductResponseVO;
import com.xingyun.training.product.client.facade.ProductFacade;
import com.xingyun.training.product.common.domain.constants.PageConstants;
import com.xingyun.training.product.common.domain.constants.ProductApiConstants;
import com.xingyun.training.product.common.domain.dto.PageResult;
import com.xingyun.training.product.common.domain.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * <p> @description 商品 HTTP 入口。
 *
 * @author : 李松岩
 * @date : 2026-12-15
 **/
@Tag(name = "商品接口")
@RestController
@RequiredArgsConstructor
public class ProductController {

    private final ProductFacade facade;

    /** 发布商品。 */
    @Operation(summary = "发布商品")
    @PostMapping(ProductApiConstants.PRODUCTS)
    public ApiResponse<ProductResponseVO> createProduct(@Valid @RequestBody ProductCreateRequestVO vo) {
        var response = facade.createProduct(ProductRequestConverter.INSTANCE.toRequest(vo));
        return ProductVOConverter.INSTANCE.toResponse(response);
    }

    /** 查询商品详情。 */
    @Operation(summary = "查询商品详情")
    @GetMapping(ProductApiConstants.PRODUCT_DETAIL)
    public ApiResponse<ProductResponseVO> detail(@PathVariable("id") Long id) {
        var response = facade.detail(id);
        return ProductVOConverter.INSTANCE.toResponse(response);
    }

    /** 分页查询商品。 */
    @Operation(summary = "分页查询商品")
    @GetMapping(ProductApiConstants.PRODUCT_PAGE)
    public ApiResponse<PageResult<ProductResponseVO>> page(
            @RequestParam(name = PageConstants.PARAM_PAGE, defaultValue = PageConstants.DEFAULT_PAGE_TEXT) int page,
            @RequestParam(name = PageConstants.PARAM_SIZE, defaultValue = PageConstants.DEFAULT_SIZE_TEXT) int size,
            @RequestParam(name = PageConstants.PARAM_KEYWORD, required = false) String keyword,
            @RequestParam(name = PageConstants.PARAM_STATUS, required = false) String status,
            @RequestParam(name = PageConstants.PARAM_CATEGORY_ID, required = false) Long categoryId) {
        var response = facade.page(page, size, keyword, status, categoryId);
        return ProductVOConverter.INSTANCE.toPageResponse(response);
    }

    /** 上架商品。 */
    @Operation(summary = "上架商品")
    @PutMapping(ProductApiConstants.PRODUCT_ON)
    public ApiResponse<Void> onShelf(@PathVariable("id") Long id) {
        return facade.onShelf(id);
    }

    /** 下架商品。 */
    @Operation(summary = "下架商品")
    @PutMapping(ProductApiConstants.PRODUCT_OFF)
    public ApiResponse<Void> offShelf(@PathVariable("id") Long id) {
        return facade.offShelf(id);
    }
}
