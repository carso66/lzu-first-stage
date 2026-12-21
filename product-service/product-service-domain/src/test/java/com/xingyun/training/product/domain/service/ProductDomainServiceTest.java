package com.xingyun.training.product.domain.service;

import com.xingyun.training.product.common.enums.product.CommonStatusEnum;
import com.xingyun.training.product.common.enums.product.ProductStatusEnum;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.attribute.root.AttributeTemplate;
import com.xingyun.training.product.domain.aggregate.category.root.Category;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.root.Product;
import com.xingyun.training.product.domain.aggregate.product.valueobject.Price;
import com.xingyun.training.product.domain.aggregate.product.valueobject.Stock;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * <p> @description 单元测试：ProductDomainServiceTest。
 *
 * @author : 李松岩
 * @date : 2026-12-17
 **/
class ProductDomainServiceTest {

    private Category enabledCategory() {
        Category category = new Category();
        category.setId(3L);
        category.setParentId(2L);
        category.setStatus(CommonStatusEnum.ENABLED);
        return category;
    }

    private AttributeTemplate template(String name, boolean required) {
        AttributeTemplate template = new AttributeTemplate();
        template.setCategoryId(3L);
        template.setName(name);
        template.setRequired(required);
        return template;
    }

    private Sku sku(long cents, int quantity, CommonStatusEnum status) {
        Sku sku = new Sku();
        sku.setSpec("白色 M 码");
        sku.setPrice(Price.of(cents));
        sku.setStock(Stock.of(quantity));
        sku.setStatus(status);
        return sku;
    }

    private Product validProduct() {
        Product product = new Product();
        product.setName("纯棉短袖 T 恤");
        product.setCategoryId(3L);
        product.setStatus(ProductStatusEnum.DRAFT);
        product.setAttributes(Map.of("颜色", "白色", "尺码", "M"));
        product.setSkus(List.of(sku(9900L, 1, CommonStatusEnum.ENABLED)));
        return product;
    }

    @Test
    void validateForPublishPassesWithValidInputsAndOptionalTemplateOmitted() {
        // Arrange
        Product product = validProduct();
        Category category = enabledCategory();
        List<AttributeTemplate> templates = List.of(
                template("颜色", true),
                template("尺码", true),
                template("面料", false)
        );

        // Act & Assert
        assertDoesNotThrow(() -> ProductDomainService.validateForPublish(product, category, templates));
    }

    @Test
    void validateForPublishPassesWithEmptyTemplatesAndZeroStock() {
        // Arrange
        Product product = validProduct();
        product.setAttributes(null);
        product.setSkus(List.of(sku(9900L, 0, CommonStatusEnum.ENABLED)));
        Category category = enabledCategory();

        // Act & Assert
        assertDoesNotThrow(() -> ProductDomainService.validateForPublish(product, category, null));
        assertDoesNotThrow(() -> ProductDomainService.validateForPublish(product, category, List.of()));
    }

    @Test
    void validateForPublishRejectsNullProductOrDisabledCategory() {
        // Arrange
        Product product = validProduct();
        Category disabled = enabledCategory();
        disabled.setStatus(CommonStatusEnum.DISABLED);
        Category nullStatus = enabledCategory();
        nullStatus.setStatus(null);
        List<AttributeTemplate> templates = List.of();

        // Act
        BizException nullProductEx = assertThrows(BizException.class,
                () -> ProductDomainService.validateForPublish(null, enabledCategory(), templates));
        BizException nullCategoryEx = assertThrows(BizException.class,
                () -> ProductDomainService.validateForPublish(product, null, templates));
        BizException disabledCategoryEx = assertThrows(BizException.class,
                () -> ProductDomainService.validateForPublish(product, disabled, templates));
        BizException nullStatusEx = assertThrows(BizException.class,
                () -> ProductDomainService.validateForPublish(product, nullStatus, templates));

        // Assert
        assertEquals(ProductServiceErrorCode.PARAM_ERROR, nullProductEx.getErrorCode());
        assertEquals(ProductServiceErrorCode.PARAM_ERROR, nullCategoryEx.getErrorCode());
        assertEquals(ProductServiceErrorCode.PARAM_ERROR, disabledCategoryEx.getErrorCode());
        assertEquals(ProductServiceErrorCode.PARAM_ERROR, nullStatusEx.getErrorCode());
    }

    @Test
    void validateForPublishRejectsMissingOrBlankRequiredAttribute() {
        // Arrange
        Category category = enabledCategory();
        List<AttributeTemplate> templates = List.of(template("颜色", true), template("面料", false));

        Product nullAttrs = validProduct();
        nullAttrs.setAttributes(null);

        Product missingKey = validProduct();
        missingKey.setAttributes(Map.of("面料", "纯棉"));

        Product nullVal = validProduct();
        Map<String, String> nullValMap = new HashMap<>();
        nullValMap.put("颜色", null);
        nullVal.setAttributes(nullValMap);

        Product blankVal = validProduct();
        blankVal.setAttributes(Map.of("颜色", "   "));

        // Act
        BizException ex1 = assertThrows(BizException.class,
                () -> ProductDomainService.validateForPublish(nullAttrs, category, templates));
        BizException ex2 = assertThrows(BizException.class,
                () -> ProductDomainService.validateForPublish(missingKey, category, templates));
        BizException ex3 = assertThrows(BizException.class,
                () -> ProductDomainService.validateForPublish(nullVal, category, templates));
        BizException ex4 = assertThrows(BizException.class,
                () -> ProductDomainService.validateForPublish(blankVal, category, templates));

        // Assert
        assertEquals(ProductServiceErrorCode.ATTRIBUTE_REQUIRED, ex1.getErrorCode());
        assertEquals(ProductServiceErrorCode.ATTRIBUTE_REQUIRED, ex2.getErrorCode());
        assertEquals(ProductServiceErrorCode.ATTRIBUTE_REQUIRED, ex3.getErrorCode());
        assertEquals(ProductServiceErrorCode.ATTRIBUTE_REQUIRED, ex4.getErrorCode());
    }

    @Test
    void validateForPublishRejectsEmptyOrInvalidSkus() {
        // Arrange
        Category category = enabledCategory();
        List<AttributeTemplate> templates = List.of();

        Product nullSkus = validProduct();
        nullSkus.setSkus(null);

        Product emptySkus = validProduct();
        emptySkus.setSkus(Collections.emptyList());

        Product containsNullSku = validProduct();
        containsNullSku.setSkus(Arrays.asList(sku(9900L, 1, CommonStatusEnum.ENABLED), null));

        Sku missingPriceSku = sku(9900L, 1, CommonStatusEnum.ENABLED);
        missingPriceSku.setPrice(null);
        Product missingPrice = validProduct();
        missingPrice.setSkus(List.of(sku(9900L, 1, CommonStatusEnum.ENABLED), missingPriceSku));

        Sku missingStockSku = sku(9900L, 1, CommonStatusEnum.ENABLED);
        missingStockSku.setStock(null);
        Product missingStock = validProduct();
        missingStock.setSkus(List.of(missingStockSku));

        // Act
        BizException ex1 = assertThrows(BizException.class,
                () -> ProductDomainService.validateForPublish(nullSkus, category, templates));
        BizException ex2 = assertThrows(BizException.class,
                () -> ProductDomainService.validateForPublish(emptySkus, category, templates));
        BizException ex3 = assertThrows(BizException.class,
                () -> ProductDomainService.validateForPublish(containsNullSku, category, templates));
        BizException ex4 = assertThrows(BizException.class,
                () -> ProductDomainService.validateForPublish(missingPrice, category, templates));
        BizException ex5 = assertThrows(BizException.class,
                () -> ProductDomainService.validateForPublish(missingStock, category, templates));

        // Assert
        assertEquals(ProductServiceErrorCode.PARAM_ERROR, ex1.getErrorCode());
        assertEquals(ProductServiceErrorCode.PARAM_ERROR, ex2.getErrorCode());
        assertEquals(ProductServiceErrorCode.PARAM_ERROR, ex3.getErrorCode());
        assertEquals(ProductServiceErrorCode.PARAM_ERROR, ex4.getErrorCode());
        assertEquals(ProductServiceErrorCode.PARAM_ERROR, ex5.getErrorCode());
    }

    @Test
    void validateForOnShelfPassesWithAtLeastOneEnabledZeroStockSku() {
        // Arrange
        Product product = validProduct();
        product.setSkus(List.of(
                sku(9900L, 10, CommonStatusEnum.DISABLED),
                sku(9900L, 0, CommonStatusEnum.ENABLED)
        ));
        Category category = enabledCategory();
        List<AttributeTemplate> templates = List.of(template("颜色", true));

        // Act & Assert
        assertDoesNotThrow(() -> ProductDomainService.validateForOnShelf(product, category, templates));
    }

    @Test
    void validateForOnShelfRejectsDisabledCategoryOrMissingRequiredAttribute() {
        // Arrange
        Product product = validProduct();
        Category disabled = enabledCategory();
        disabled.setStatus(CommonStatusEnum.DISABLED);
        List<AttributeTemplate> templates = List.of(template("面料", true));

        // Act
        BizException categoryEx = assertThrows(BizException.class,
                () -> ProductDomainService.validateForOnShelf(product, disabled, List.of()));
        BizException attrEx = assertThrows(BizException.class,
                () -> ProductDomainService.validateForOnShelf(product, enabledCategory(), templates));

        // Assert
        assertEquals(ProductServiceErrorCode.PARAM_ERROR, categoryEx.getErrorCode());
        assertEquals(ProductServiceErrorCode.ATTRIBUTE_REQUIRED, attrEx.getErrorCode());
    }

    @Test
    void validateForOnShelfRejectsWhenNoEnabledValidSkuExists() {
        // Arrange
        Category category = enabledCategory();
        List<AttributeTemplate> templates = List.of();

        Product allDisabled = validProduct();
        allDisabled.setSkus(List.of(sku(9900L, 10, CommonStatusEnum.DISABLED)));

        Product nullStatusSku = validProduct();
        nullStatusSku.setSkus(List.of(sku(9900L, 10, null)));

        Product emptySkus = validProduct();
        emptySkus.setSkus(List.of());

        // Act
        BizException ex1 = assertThrows(BizException.class,
                () -> ProductDomainService.validateForOnShelf(allDisabled, category, templates));
        BizException ex2 = assertThrows(BizException.class,
                () -> ProductDomainService.validateForOnShelf(nullStatusSku, category, templates));
        BizException ex3 = assertThrows(BizException.class,
                () -> ProductDomainService.validateForOnShelf(emptySkus, category, templates));

        // Assert
        assertEquals(ProductServiceErrorCode.PARAM_ERROR, ex1.getErrorCode());
        assertEquals(ProductServiceErrorCode.PARAM_ERROR, ex2.getErrorCode());
        assertEquals(ProductServiceErrorCode.PARAM_ERROR, ex3.getErrorCode());
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 5, 100})
    void validateDeductQuantityAcceptsPositiveValues(int quantity) {
        // Arrange & Act & Assert
        assertDoesNotThrow(() -> ProductDomainService.validateDeductQuantity(quantity));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1, -10})
    void validateDeductQuantityRejectsNonPositiveValues(int quantity) {
        // Arrange
        ProductServiceErrorCode expected = ProductServiceErrorCode.PARAM_ERROR;

        // Act
        BizException ex = assertThrows(BizException.class,
                () -> ProductDomainService.validateDeductQuantity(quantity));

        // Assert
        assertEquals(expected, ex.getErrorCode());
    }
}
