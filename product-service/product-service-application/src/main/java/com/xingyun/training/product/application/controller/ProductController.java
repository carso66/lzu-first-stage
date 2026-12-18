package com.xingyun.training.product.application.controller;

import com.xingyun.training.product.application.converter.WebProductConverter;
import com.xingyun.training.product.application.vo.ProductRequests;
import com.xingyun.training.product.application.vo.ProductViews;
import com.xingyun.training.product.client.facade.ProductFacade;
import com.xingyun.training.product.common.api.ApiResponse;
import com.xingyun.training.product.common.api.PageResult;
import com.xingyun.training.product.common.constants.PageConstants;
import com.xingyun.training.product.common.constants.ProductApiConstants;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.function.Function;

/** 商品域 HTTP 入口，负责参数校验与请求、响应转换。 */
@RestController
@RequiredArgsConstructor
public class ProductController {
    private static final WebProductConverter CONVERTER = WebProductConverter.INSTANCE;
    private final ProductFacade facade;

    /** 新建类目并返回数据库分配的 ID。 */
    @PostMapping(ProductApiConstants.CATEGORY_BASE)
    public ApiResponse<ProductViews.Category> createCategory(@Valid @RequestBody ProductRequests.CreateCategory request) {
        return map(facade.createCategory(CONVERTER.toRequest(request)), CONVERTER::toView);
    }

    /** 更新类目填写的字段，支持移动到另一个父类目。 */
    @PutMapping(ProductApiConstants.CATEGORY_ITEM)
    public ApiResponse<ProductViews.Category> updateCategory(@Positive @PathVariable("id") Long id,
            @Valid @RequestBody ProductRequests.UpdateCategory request) {
        return map(facade.updateCategory(id, CONVERTER.toRequest(request)), CONVERTER::toView);
    }

    /** 返回已组装的多层类目树。 */
    @GetMapping(ProductApiConstants.CATEGORY_TREE)
    public ApiResponse<List<ProductViews.Category>> categoryTree() {
        return map(facade.categoryTree(), CONVERTER::toCategories);
    }

    /** 为指定类目添加属性模板。 */
    @PostMapping(ProductApiConstants.ATTRIBUTE_TEMPLATES)
    public ApiResponse<ProductViews.Template> createAttributeTemplate(
            @Valid @RequestBody ProductRequests.CreateTemplate request) {
        return map(facade.createAttributeTemplate(CONVERTER.toRequest(request)), CONVERTER::toView);
    }

    /** 查询属性模板，提供类目 ID 时只查该类目。 */
    @GetMapping(ProductApiConstants.ATTRIBUTE_TEMPLATES)
    public ApiResponse<List<ProductViews.Template>> listAttributeTemplates(
            @RequestParam(name = PageConstants.PARAM_CATEGORY_ID, required = false) @Positive Long categoryId) {
        return map(facade.listAttributeTemplates(categoryId), CONVERTER::toTemplates);
    }

    /** 校验卖家资格后，创建草稿商品和它的 SKU。 */
    @PostMapping(ProductApiConstants.PRODUCT_BASE)
    public ApiResponse<ProductViews.Product> createProduct(@Valid @RequestBody ProductRequests.CreateProduct request) {
        return map(facade.createProduct(CONVERTER.toRequest(request)), CONVERTER::toView);
    }

    /** 按商品 ID 查询 SPU 信息及其 SKU。 */
    @GetMapping(ProductApiConstants.PRODUCT_ITEM)
    public ApiResponse<ProductViews.Product> detail(@Positive @PathVariable("id") Long id) {
        return map(facade.detail(id), CONVERTER::toView);
    }

    /** 按关键词、状态和类目分页查询商品。 */
    @GetMapping(ProductApiConstants.PRODUCT_PAGE)
    public ApiResponse<PageResult<ProductViews.Product>> page(
            @RequestParam(name = PageConstants.PARAM_PAGE, defaultValue = PageConstants.DEFAULT_PAGE_TEXT) int page,
            @RequestParam(name = PageConstants.PARAM_SIZE, defaultValue = PageConstants.DEFAULT_SIZE_TEXT) int size,
            @RequestParam(name = PageConstants.PARAM_KEYWORD, required = false) String keyword,
            @RequestParam(name = PageConstants.PARAM_STATUS, required = false) String status,
            @RequestParam(name = PageConstants.PARAM_CATEGORY_ID, required = false) @Positive Long categoryId) {
        return map(facade.page(page, size, keyword, status, categoryId), CONVERTER::toPage);
    }

    /** 校验当前商品满足上架条件后将它设为 ON。 */
    @PutMapping(ProductApiConstants.PRODUCT_ON)
    public ApiResponse<Void> onShelf(@Positive @PathVariable("id") Long id) {
        return facade.onShelf(id);
    }

    /** 将商品设为 OFF，后续库存扣减会被拒绝。 */
    @PutMapping(ProductApiConstants.PRODUCT_OFF)
    public ApiResponse<Void> offShelf(@Positive @PathVariable("id") Long id) {
        return facade.offShelf(id);
    }

    /** 为交易服务查询单个 SKU 的价格、库存和可售状态。 */
    @GetMapping(ProductApiConstants.SKU_DETAIL)
    public ApiResponse<ProductViews.Sku> getSku(@Positive @PathVariable("skuId") Long skuId) {
        return map(facade.getSku(skuId), CONVERTER::toView);
    }

    /** 为交易服务扣减指定数量的可售 SKU 库存。 */
    @PostMapping(ProductApiConstants.SKU_DEDUCT)
    public ApiResponse<Boolean> deductStock(@Positive @PathVariable("skuId") Long skuId,
            @Valid @RequestBody ProductRequests.DeductStock request) {
        return facade.deductStock(skuId, CONVERTER.toRequest(request));
    }

    private <T, R> ApiResponse<R> map(ApiResponse<T> response, Function<T, R> convert) {
        return new ApiResponse<>(response.getCode(), response.getMessage(), convert.apply(response.getData()));
    }
}
