package com.xingyun.training.product.domain.service;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.domain.model.attribute.AttributeTemplate;
import com.xingyun.training.product.domain.model.category.Category;
import com.xingyun.training.product.domain.model.product.Product;
import com.xingyun.training.product.domain.model.product.Sku;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * <p> @description 商品领域服务测试：发布、上架与扣减数量规则。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
class ProductDomainServiceTest {

    private Category category(CommonStatus status) {
        Category category = new Category();
        category.setId(1L);
        category.setStatus(status);
        return category;
    }

    private AttributeTemplate requiredTemplate(String name) {
        AttributeTemplate template = new AttributeTemplate();
        template.setName(name);
        template.setRequired(true);
        return template;
    }

    private Sku sku(Long price, Integer stock, Integer status) {
        Sku sku = new Sku();
        sku.setPrice(price);
        sku.setStock(stock);
        sku.setStatus(status);
        return sku;
    }

    private Product product(Map<String, String> attributes, List<Sku> skus) {
        Product product = new Product();
        product.setAttributes(attributes);
        product.setSkus(skus);
        return product;
    }

    @Test
    void publishPassesWithEnabledCategoryRequiredAttributesAndValidSku() {
        Product product = product(Map.of("颜色", "白色"), List.of(sku(9900L, 10, 1)));
        assertDoesNotThrow(() -> ProductDomainService.validateForPublish(
                product, category(CommonStatus.ENABLED), List.of(requiredTemplate("颜色"))));
    }

    @Test
    void publishRejectsDisabledCategory() {
        Product product = product(Map.of(), List.of(sku(9900L, 10, 1)));
        assertEquals(ErrorCode.PARAM_ERROR.getCode(),
                assertThrows(BizException.class, () -> ProductDomainService.validateForPublish(
                        product, category(CommonStatus.DISABLED), List.of())).getCode());
    }

    @Test
    void publishRejectsMissingRequiredAttribute() {
        Product product = product(Map.of("尺码", "M"), List.of(sku(9900L, 10, 1)));
        assertEquals(ErrorCode.ATTRIBUTE_REQUIRED.getCode(),
                assertThrows(BizException.class, () -> ProductDomainService.validateForPublish(
                        product, category(CommonStatus.ENABLED), List.of(requiredTemplate("颜色")))).getCode());
    }

    @Test
    void publishRejectsEmptySkuList() {
        Product product = product(Map.of(), List.of());
        assertEquals(ErrorCode.PARAM_ERROR.getCode(),
                assertThrows(BizException.class, () -> ProductDomainService.validateForPublish(
                        product, category(CommonStatus.ENABLED), List.of())).getCode());
    }

    @Test
    void publishRejectsIllegalPriceOrStock() {
        Product negativePrice = product(Map.of(), List.of(sku(-1L, 10, 1)));
        Product negativeStock = product(Map.of(), List.of(sku(9900L, -1, 1)));
        assertEquals(ErrorCode.PARAM_ERROR.getCode(),
                assertThrows(BizException.class, () -> ProductDomainService.validateForPublish(
                        negativePrice, category(CommonStatus.ENABLED), List.of())).getCode());
        assertEquals(ErrorCode.PARAM_ERROR.getCode(),
                assertThrows(BizException.class, () -> ProductDomainService.validateForPublish(
                        negativeStock, category(CommonStatus.ENABLED), List.of())).getCode());
    }

    @Test
    void onShelfPassesWhenAtLeastOneEnabledSku() {
        Product product = product(Map.of("颜色", "白色"), List.of(sku(9900L, 0, 1)));
        assertDoesNotThrow(() -> ProductDomainService.validateForOnShelf(
                product, category(CommonStatus.ENABLED), List.of(requiredTemplate("颜色"))));
    }

    @Test
    void onShelfRejectsWhenNoAvailableSku() {
        Product product = product(Map.of(), List.of(sku(9900L, 5, 0), sku(8800L, 5, 0)));
        assertEquals(ErrorCode.PARAM_ERROR.getCode(),
                assertThrows(BizException.class, () -> ProductDomainService.validateForOnShelf(
                        product, category(CommonStatus.ENABLED), List.of())).getCode());
    }

    @Test
    void deductQuantityRejectsLessThanOne() {
        assertEquals(ErrorCode.PARAM_ERROR.getCode(),
                assertThrows(BizException.class, () -> ProductDomainService.validateDeductQuantity(0)).getCode());
        assertDoesNotThrow(() -> ProductDomainService.validateDeductQuantity(1));
    }
}
