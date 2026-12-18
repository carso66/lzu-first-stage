package com.xingyun.training.product.domain.service;

import com.xingyun.training.product.common.enums.category.CommonStatus;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.root.Product;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * <p> @description 商品领域规则单测：发布校验 + 上架复检。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
class ProductDomainServiceTest {

    private Category enabledCategory() {
        Category category = new Category();
        category.setStatus(CommonStatus.ENABLED);
        return category;
    }

    private Product productWithSku(long price, int stock, int skuStatus) {
        Sku sku = new Sku();
        sku.setPrice(price);
        sku.setStock(stock);
        sku.setStatus(skuStatus);
        Product product = new Product();
        product.setSkus(List.of(sku));
        return product;
    }

    @Test
    void validatePublishRejectsDisabledCategory() {
        Category category = new Category();
        category.setStatus(CommonStatus.DISABLED);
        BizException ex = assertThrows(BizException.class,
                () -> ProductDomainService.validatePublish(productWithSku(100L, 1, 1), category, List.of()));
        assertEquals(ProductServiceErrorCode.CATEGORY_NOT_FOUND.getCode(), ex.getCode());
    }

    @Test
    void validatePublishRejectsMissingRequiredAttribute() {
        AttributeTemplate template = new AttributeTemplate();
        template.setName("品牌");
        template.setRequired(true);
        Product product = productWithSku(100L, 1, 1);
        product.setAttributes(Map.of());
        BizException ex = assertThrows(BizException.class,
                () -> ProductDomainService.validatePublish(product, enabledCategory(), List.of(template)));
        assertEquals(ProductServiceErrorCode.ATTRIBUTE_REQUIRED.getCode(), ex.getCode());
    }

    @Test
    void validatePublishRejectsNoSku() {
        Product product = new Product();
        product.setSkus(List.of());
        BizException ex = assertThrows(BizException.class,
                () -> ProductDomainService.validatePublish(product, enabledCategory(), List.of()));
        assertEquals(ProductServiceErrorCode.PARAM_ERROR.getCode(), ex.getCode());
    }

    @Test
    void validatePublishRejectsNegativePrice() {
        BizException ex = assertThrows(BizException.class,
                () -> ProductDomainService.validatePublish(productWithSku(-1L, 1, 1), enabledCategory(), List.of()));
        assertEquals(ProductServiceErrorCode.PARAM_ERROR.getCode(), ex.getCode());
    }

    @Test
    void validatePublishRejectsNegativeStock() {
        BizException ex = assertThrows(BizException.class,
                () -> ProductDomainService.validatePublish(productWithSku(100L, -1, 1), enabledCategory(), List.of()));
        assertEquals(ProductServiceErrorCode.PARAM_ERROR.getCode(), ex.getCode());
    }

    @Test
    void validatePublishAllowsValidProduct() {
        assertDoesNotThrow(() -> ProductDomainService.validatePublish(
                productWithSku(100L, 1, 1), enabledCategory(), List.of()));
    }

    @Test
    void validateOnShelfRejectsNoAvailableSku() {
        Product product = productWithSku(100L, 1, 0);
        BizException ex = assertThrows(BizException.class,
                () -> ProductDomainService.validateOnShelf(product, enabledCategory(), List.of()));
        assertEquals(ProductServiceErrorCode.PARAM_ERROR.getCode(), ex.getCode());
    }

    @Test
    void validateOnShelfAllowsAvailableSku() {
        assertDoesNotThrow(() -> ProductDomainService.validateOnShelf(
                productWithSku(100L, 0, 1), enabledCategory(), List.of()));
    }
}
