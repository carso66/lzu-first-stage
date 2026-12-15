package com.xingyun.training.product.domain.service;

import com.xingyun.training.product.common.enums.category.CommonStatusEnum;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.root.Product;
import com.xingyun.training.product.domain.aggregate.product.valueobject.Price;
import com.xingyun.training.product.domain.aggregate.product.valueobject.Stock;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * <p> @description 单元测试：ProductDomainServiceTest，覆盖发布/上架的 4001、4004、4103、4402、4403。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
class ProductDomainServiceTest {

    private static final long PRICE = 9900L;
    private static final int STOCK = 10;
    private static final int ON_SALE = CommonStatusEnum.ENABLED.getCode();
    private static final int OFF_SALE = CommonStatusEnum.DISABLED.getCode();
    private static final String COLOR = "颜色";

    private static Category enabledCategory() {
        Category category = new Category();
        category.setId(1L);
        category.setStatus(CommonStatusEnum.ENABLED.getCode());
        return category;
    }

    private static Sku sku(long price, int stock, int status) {
        Sku sku = new Sku();
        sku.setPrice(new Price(price));
        sku.setStock(new Stock(stock));
        sku.setStatus(status);
        return sku;
    }

    private static Product product(Map<String, String> attributes, Sku... skus) {
        Product product = new Product();
        product.setName("连衣裙");
        product.setCategoryId(1L);
        product.setAttributes(attributes);
        product.setSkus(List.of(skus));
        return product;
    }

    @Test
    void validatePublishShouldPassForCompleteProduct() {
        Product product = product(Map.of(COLOR, "白"), sku(PRICE, STOCK, ON_SALE));

        assertDoesNotThrow(() -> ProductDomainService.validatePublish(product, enabledCategory(), List.of(COLOR)));
    }

    @Test
    void validatePublishShouldRejectMissingCategory() {
        Product product = product(Map.of(), sku(PRICE, STOCK, ON_SALE));

        BizException ex = assertThrows(BizException.class,
                () -> ProductDomainService.validatePublish(product, null, List.of()));

        assertEquals(ProductServiceErrorCode.CATEGORY_NOT_FOUND.getCode(), ex.getCode());
    }

    @Test
    void validatePublishShouldRejectDisabledCategory() {
        Product product = product(Map.of(), sku(PRICE, STOCK, ON_SALE));
        Category disabled = enabledCategory();
        disabled.setStatus(CommonStatusEnum.DISABLED.getCode());

        BizException ex = assertThrows(BizException.class,
                () -> ProductDomainService.validatePublish(product, disabled, List.of()));

        assertEquals(ProductServiceErrorCode.CATEGORY_NOT_FOUND.getCode(), ex.getCode());
    }

    @Test
    void validatePublishShouldRejectMissingRequiredAttribute() {
        Product product = product(new HashMap<>(), sku(PRICE, STOCK, ON_SALE));

        BizException ex = assertThrows(BizException.class,
                () -> ProductDomainService.validatePublish(product, enabledCategory(), List.of(COLOR)));

        assertEquals(ProductServiceErrorCode.ATTRIBUTE_REQUIRED.getCode(), ex.getCode());
    }

    @Test
    void validatePublishShouldRejectBlankRequiredAttribute() {
        Product product = product(Map.of(COLOR, "   "), sku(PRICE, STOCK, ON_SALE));

        BizException ex = assertThrows(BizException.class,
                () -> ProductDomainService.validatePublish(product, enabledCategory(), List.of(COLOR)));

        assertEquals(ProductServiceErrorCode.ATTRIBUTE_REQUIRED.getCode(), ex.getCode());
    }

    @Test
    void validatePublishShouldRejectProductWithoutSku() {
        Product product = product(Map.of());

        BizException ex = assertThrows(BizException.class,
                () -> ProductDomainService.validatePublish(product, enabledCategory(), List.of()));

        assertEquals(ProductServiceErrorCode.PRODUCT_NO_AVAILABLE_SKU.getCode(), ex.getCode());
    }

    @Test
    void validatePublishShouldRejectNonPositivePrice() {
        Product product = product(Map.of(), sku(0L, STOCK, ON_SALE));

        BizException ex = assertThrows(BizException.class,
                () -> ProductDomainService.validatePublish(product, enabledCategory(), List.of()));

        assertEquals(ProductServiceErrorCode.PRICE_INVALID.getCode(), ex.getCode());
    }

    @Test
    void validatePublishShouldRejectNegativeStock() {
        Product product = product(Map.of(), sku(PRICE, STOCK, ON_SALE));
        product.getSkus().get(0).setStock(new Stock(-1));

        BizException ex = assertThrows(BizException.class,
                () -> ProductDomainService.validatePublish(product, enabledCategory(), List.of()));

        assertEquals(ProductServiceErrorCode.STOCK_INVALID.getCode(), ex.getCode());
    }

    @Test
    void validateOnShelfShouldRejectWhenAllSkuDisabled() {
        Product product = product(Map.of(), sku(PRICE, STOCK, OFF_SALE), sku(PRICE, STOCK, OFF_SALE));

        BizException ex = assertThrows(BizException.class,
                () -> ProductDomainService.validateOnShelf(product, enabledCategory(), List.of()));

        assertEquals(ProductServiceErrorCode.PRODUCT_NO_AVAILABLE_SKU.getCode(), ex.getCode());
    }

    @Test
    void validateOnShelfShouldPassWhenAtLeastOneSkuEnabled() {
        Product product = product(Map.of(), sku(PRICE, STOCK, OFF_SALE), sku(PRICE, STOCK, ON_SALE));

        assertDoesNotThrow(() -> ProductDomainService.validateOnShelf(product, enabledCategory(), List.of()));
    }
}
