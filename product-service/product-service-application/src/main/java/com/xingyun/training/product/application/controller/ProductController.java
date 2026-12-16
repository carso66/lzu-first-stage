package com.xingyun.training.product.application.controller;

import com.xingyun.training.product.application.converter.ProductRequestConverter;
import com.xingyun.training.product.application.converter.ProductVOConverter;
import com.xingyun.training.product.application.domain.request.product.ProductCreateRequestVO;
import com.xingyun.training.product.application.domain.request.product.ProductIdRequestVO;
import com.xingyun.training.product.application.domain.request.product.ProductPageRequestVO;
import com.xingyun.training.product.application.domain.request.product.SkuDetailRequestVO;
import com.xingyun.training.product.application.domain.request.product.StockDeductRequestVO;
import com.xingyun.training.product.application.domain.response.product.ProductResponseVO;
import com.xingyun.training.product.application.domain.response.product.SkuResponseVO;
import com.xingyun.training.product.client.facade.ProductFacade;
import com.xingyun.training.product.client.response.ProductResponse;
import com.xingyun.training.product.common.domain.dto.PageResult;
import com.xingyun.training.product.common.domain.response.ApiResponse;
import com.xingyun.training.product.common.util.ResponseUtil;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * <p> @description 商品 HTTP 控制器：**无类级前缀，方法写全路径**（D17）；
 * <p> 内部 SKU 两个接口也挂在这里，不新开 InternalSkuController（D17）。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
@RestController
public class ProductController {

    private final ProductFacade productFacade;

    public ProductController(ProductFacade productFacade) {
        this.productFacade = productFacade;
    }

    /**
     * 发布商品（SPU + SKU），落库状态 DRAFT。
     */
    @PostMapping("/api/products/create")
    public ApiResponse<ProductResponseVO> create(@Valid @RequestBody ProductCreateRequestVO vo) {
        return ResponseUtil.success(ProductVOConverter.INSTANCE.toVO(
                productFacade.createProduct(ProductRequestConverter.INSTANCE.toRequest(vo)).getData()));
    }

    /**
     * 商品详情。
     */
    @PostMapping("/api/products/detail")
    public ApiResponse<ProductResponseVO> detail(@Valid @RequestBody ProductIdRequestVO vo) {
        return ResponseUtil.success(ProductVOConverter.INSTANCE.toVO(
                productFacade.detail(ProductRequestConverter.INSTANCE.toRequest(vo)).getData()));
    }

    /**
     * 商品分页。
     */
    @PostMapping("/api/products/page")
    public ApiResponse<PageResult<ProductResponseVO>> page(@Valid @RequestBody ProductPageRequestVO vo) {
        PageResult<ProductResponse> data =
                productFacade.page(ProductRequestConverter.INSTANCE.toRequest(vo)).getData();
        List<ProductResponseVO> list = data.getList() == null
                ? List.of()
                : data.getList().stream().map(ProductVOConverter.INSTANCE::toVO).toList();
        return ResponseUtil.success(PageResult.of(list, data.getTotal(), data.getPage(), data.getSize()));
    }

    /**
     * 上架：复检类目、必填属性与可用 SKU。
     */
    @PostMapping("/api/products/on")
    public ApiResponse<Void> onShelf(@Valid @RequestBody ProductIdRequestVO vo) {
        productFacade.onShelf(ProductRequestConverter.INSTANCE.toRequest(vo));
        return ResponseUtil.success();
    }

    /**
     * 下架。
     */
    @PostMapping("/api/products/off")
    public ApiResponse<Void> offShelf(@Valid @RequestBody ProductIdRequestVO vo) {
        productFacade.offShelf(ProductRequestConverter.INSTANCE.toRequest(vo));
        return ResponseUtil.success();
    }

    /**
     * 内部 SKU 查询（供 W3 支付域）。
     */
    @PostMapping("/internal/skus/detail")
    public ApiResponse<SkuResponseVO> getSku(@Valid @RequestBody SkuDetailRequestVO vo) {
        return ResponseUtil.success(ProductVOConverter.INSTANCE.toVO(
                productFacade.getSku(ProductRequestConverter.INSTANCE.toRequest(vo)).getData()));
    }

    /**
     * 内部扣库存（条件更新，供 W3 支付域）。
     */
    @PostMapping("/internal/skus/deduct")
    public ApiResponse<Boolean> deductStock(@Valid @RequestBody StockDeductRequestVO vo) {
        return productFacade.deductStock(ProductRequestConverter.INSTANCE.toRequest(vo));
    }
}
