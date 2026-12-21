package com.xingyun.training.product.domain.service;

import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.model.attribute.AttributeTemplate;
import com.xingyun.training.product.domain.model.category.Category;
import com.xingyun.training.product.domain.model.product.Price;
import com.xingyun.training.product.domain.model.product.Product;
import com.xingyun.training.product.domain.model.product.Sku;
import com.xingyun.training.product.domain.model.product.Stock;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * <p> @description 商品领域服务测试：发布、上架与扣减规则。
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
        sku.setSpec("白色 M 码");
        sku.setPrice(price == null ? null : Price.of(price));
        sku.setStock(stock == null ? null : Stock.of(stock));
        sku.setStatus(status);
        return sku;
    }

    private Product product(Map<String, String> attributes, List<Sku> skus) {
        Product product = new Product();
        product.setName(" 纯棉短袖T恤 ");
        product.setAttributes(attributes);
        product.setSkus(skus);
        return product;
    }

    @Test
    void publishPassesAndNormalizesNameAndSpec() {
        Product product = product(Map.of("颜色", "白色"), List.of(sku(9900L, 10, 1)));
        assertDoesNotThrow(() -> ProductDomainService.validateForPublish(
                product, category(CommonStatus.ENABLED), List.of(requiredTemplate("颜色"))));
        assertEquals("纯棉短袖T恤", product.getName());
        assertEquals("白色 M 码", product.getSkus().get(0).getSpec());
    }

    @Test
    void publishRejectsDisabledCategory() {
        Product product = product(Map.of(), List.of(sku(9900L, 10, 1)));
        assertEquals(ProductServiceErrorCode.PARAM_ERROR.getCode(),
                assertThrows(BizException.class, () -> ProductDomainService.validateForPublish(
                        product, category(CommonStatus.DISABLED), List.of())).getCode());
    }

    @Test
    void publishRejectsMissingRequiredAttribute() {
        Product product = product(Map.of("尺码", "M"), List.of(sku(9900L, 10, 1)));
        assertEquals(ProductServiceErrorCode.ATTRIBUTE_REQUIRED.getCode(),
                assertThrows(BizException.class, () -> ProductDomainService.validateForPublish(
                        product, category(CommonStatus.ENABLED), List.of(requiredTemplate("颜色")))).getCode());
    }

    @Test
    void publishRejectsEmptySkuList() {
        Product product = product(Map.of(), List.of());
        assertEquals(ProductServiceErrorCode.PARAM_ERROR.getCode(),
                assertThrows(BizException.class, () -> ProductDomainService.validateForPublish(
                        product, category(CommonStatus.ENABLED), List.of())).getCode());
    }

    @Test
    void publishRejectsBlankNameSpecNullValueAndIllegalStatus() {
        Product blankName = product(Map.of(), List.of(sku(9900L, 10, 1)));
        blankName.setName("   ");
        assertEquals(ProductServiceErrorCode.PARAM_ERROR.getCode(),
                assertThrows(BizException.class, () -> ProductDomainService.validateForPublish(
                        blankName, category(CommonStatus.ENABLED), List.of())).getCode());

        Product blankSpec = product(Map.of(), List.of(sku(9900L, 10, 1)));
        blankSpec.getSkus().get(0).setSpec(" ");
        assertEquals(ProductServiceErrorCode.PARAM_ERROR.getCode(),
                assertThrows(BizException.class, () -> ProductDomainService.validateForPublish(
                        blankSpec, category(CommonStatus.ENABLED), List.of())).getCode());

        Product missingPrice = product(Map.of(), List.of(sku(null, 10, 1)));
        assertEquals(ProductServiceErrorCode.PARAM_ERROR.getCode(),
                assertThrows(BizException.class, () -> ProductDomainService.validateForPublish(
                        missingPrice, category(CommonStatus.ENABLED), List.of())).getCode());

        Product missingStock = product(Map.of(), List.of(sku(9900L, null, 1)));
        assertEquals(ProductServiceErrorCode.PARAM_ERROR.getCode(),
                assertThrows(BizException.class, () -> ProductDomainService.validateForPublish(
                        missingStock, category(CommonStatus.ENABLED), List.of())).getCode());

        Product badStatus = product(Map.of(), List.of(sku(9900L, 10, 2)));
        assertEquals(ProductServiceErrorCode.PARAM_ERROR.getCode(),
                assertThrows(BizException.class, () -> ProductDomainService.validateForPublish(
                        badStatus, category(CommonStatus.ENABLED), List.of())).getCode());

        Product nullSku = product(Map.of(), java.util.Arrays.asList((Sku) null));
        assertEquals(ProductServiceErrorCode.PARAM_ERROR.getCode(),
                assertThrows(BizException.class, () -> ProductDomainService.validateForPublish(
                        nullSku, category(CommonStatus.ENABLED), List.of())).getCode());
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
        assertEquals(ProductServiceErrorCode.PARAM_ERROR.getCode(),
                assertThrows(BizException.class, () -> ProductDomainService.validateForOnShelf(
                        product, category(CommonStatus.ENABLED), List.of())).getCode());
    }

    @Test
    void deductQuantityRejectsLessThanOne() {
        assertEquals(ProductServiceErrorCode.PARAM_ERROR.getCode(),
                assertThrows(BizException.class, () -> ProductDomainService.validateDeductQuantity(0)).getCode());
        assertDoesNotThrow(() -> ProductDomainService.validateDeductQuantity(1));
    }

    @Test
    void deductiblePassesForOnProductWithEnabledSku() {
        Product product = onProduct(skuWithId(1L, 1));
        assertDoesNotThrow(() -> ProductDomainService.validateDeductible(product, 1L));
    }

    @Test
    void deductibleRejectsNonOnProduct() {
        Product draft = productWithStatus(ProductStatus.DRAFT, skuWithId(1L, 1));
        assertEquals(ProductServiceErrorCode.STOCK_NOT_ENOUGH.getCode(),
                assertThrows(BizException.class,
                        () -> ProductDomainService.validateDeductible(draft, 1L)).getCode());
        Product off = productWithStatus(ProductStatus.OFF, skuWithId(1L, 1));
        assertEquals(ProductServiceErrorCode.STOCK_NOT_ENOUGH.getCode(),
                assertThrows(BizException.class,
                        () -> ProductDomainService.validateDeductible(off, 1L)).getCode());
    }

    @Test
    void deductibleRejectsDisabledSku() {
        Product product = onProduct(skuWithId(1L, 0));
        assertEquals(ProductServiceErrorCode.STOCK_NOT_ENOUGH.getCode(),
                assertThrows(BizException.class,
                        () -> ProductDomainService.validateDeductible(product, 1L)).getCode());
    }

    @Test
    void deductibleRejectsMissingProductOrSku() {
        assertEquals(ProductServiceErrorCode.SKU_NOT_FOUND.getCode(),
                assertThrows(BizException.class,
                        () -> ProductDomainService.validateDeductible(null, 1L)).getCode());
        Product product = onProduct(skuWithId(1L, 1));
        assertEquals(ProductServiceErrorCode.SKU_NOT_FOUND.getCode(),
                assertThrows(BizException.class,
                        () -> ProductDomainService.validateDeductible(product, 99L)).getCode());
    }

    private Sku skuWithId(Long id, Integer status) {
        Sku sku = sku(9900L, 5, status);
        sku.setId(id);
        return sku;
    }

    private Product onProduct(Sku sku) {
        return productWithStatus(ProductStatus.ON, sku);
    }

    private Product productWithStatus(ProductStatus status, Sku sku) {
        Product product = product(Map.of(), List.of(sku));
        product.setStatus(status);
        return product;
    }
}
