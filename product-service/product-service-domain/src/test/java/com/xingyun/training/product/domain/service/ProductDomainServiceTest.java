package com.xingyun.training.product.domain.service;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.model.attribute.AttributeTemplate;
import com.xingyun.training.product.domain.model.category.Category;
import com.xingyun.training.product.domain.model.product.Product;
import com.xingyun.training.product.domain.model.product.Sku;
import com.xingyun.training.product.domain.model.product.valueobject.Price;
import com.xingyun.training.product.domain.model.product.valueobject.Stock;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ProductDomainServiceTest {

    private final Category category = new Category();
    private final Product product = new Product();
    private final Sku sku = new Sku();
    private final List<AttributeTemplate> templates = List.of(
            template("颜色", true), template("尺码", true), template("面料", false));

    private AttributeTemplate template(String name, boolean required) {
        AttributeTemplate template = new AttributeTemplate();
        template.setCategoryId(3L);
        template.setName(name);
        template.setRequired(required);
        return template;
    }

    @BeforeEach
    void prepareShirt() {
        category.setId(3L);
        category.setStatus(CommonStatus.ENABLED);
        sku.setSpec("红色-M");
        sku.setPrice(Price.of(9900L));
        sku.setStock(Stock.of(1));
        sku.setStatus(1);
        product.setCategoryId(3L);
        product.setStatus(ProductStatus.DRAFT);
        product.setAttributes(Map.of("颜色", "红色", "尺码", "M"));
        product.setSkus(List.of(sku));
    }

    private void expect(ErrorCode code, Executable action) {
        BizException error = assertThrows(BizException.class, action);
        assertEquals(code.getCode(), error.getCode());
    }

    @Test
    void shouldAllowOptionalAttributesToBeAbsent() {
        ProductDomainService.validateForPublish(product, category, templates);
        ProductDomainService.validateRequiredAttributes(List.of(), null);
    }

    @Test
    void shouldRejectMissingOrBlankRequiredValueEvenIfSpecMentionsIt() {
        expect(ErrorCode.ATTRIBUTE_REQUIRED,
                () -> ProductDomainService.validateRequiredAttributes(templates, null));
        product.setAttributes(Map.of("尺码", "M"));
        expect(ErrorCode.ATTRIBUTE_REQUIRED,
                () -> ProductDomainService.validateForPublish(product, category, templates));
        product.setAttributes(Map.of("颜色", "红色", "尺码", "  "));
        expect(ErrorCode.ATTRIBUTE_REQUIRED,
                () -> ProductDomainService.validateForPublish(product, category, templates));
    }

    @Test
    void shouldRejectMissingOrMismatchedCategory() {
        expect(ErrorCode.CATEGORY_NOT_FOUND,
                () -> ProductDomainService.validateForPublish(product, null, templates));
        category.setId(4L);
        expect(ErrorCode.PARAM_ERROR,
                () -> ProductDomainService.validateForPublish(product, category, templates));
    }

    @Test
    void shouldRecheckCategoryWhenGoingOnShelf() {
        ProductDomainService.validateForPublish(product, category, templates);
        category.setStatus(CommonStatus.DISABLED);
        expect(ErrorCode.PARAM_ERROR,
                () -> ProductDomainService.validateForOnShelf(product, category, templates));
        assertEquals(ProductStatus.DRAFT, product.getStatus());
    }

    @Test
    void shouldRecheckNewlyRequiredAttributes() {
        ProductDomainService.validateForPublish(product, category, templates);
        templates.get(2).setRequired(true);
        expect(ErrorCode.ATTRIBUTE_REQUIRED,
                () -> ProductDomainService.validateForOnShelf(product, category, templates));
    }

    @Test
    void shouldRejectAbsentOrEmptySkus() {
        expect(ErrorCode.PARAM_ERROR, () -> ProductDomainService.validateSkus(null));
        expect(ErrorCode.PARAM_ERROR, () -> ProductDomainService.validateSkus(List.of()));
        expect(ErrorCode.PARAM_ERROR, () -> ProductDomainService.validateSkus(Collections.singletonList(null)));
    }

    @Test
    void shouldCheckEverySkuEvenAfterAValidOne() {
        Sku other = new Sku();
        product.setSkus(List.of(sku, other));
        other.setStock(Stock.of(10));
        expect(ErrorCode.PARAM_ERROR,
                () -> ProductDomainService.validateForPublish(product, category, templates));
        other.setPrice(Price.of(9900L));
        other.setStock(null);
        expect(ErrorCode.PARAM_ERROR,
                () -> ProductDomainService.validateForPublish(product, category, templates));
        other.setStock(Stock.of(10));
        other.setStatus(2);
        expect(ErrorCode.PARAM_ERROR,
                () -> ProductDomainService.validateForPublish(product, category, templates));
    }

    @Test
    void shouldDefaultStatusOnlyForNewSku() {
        sku.setStatus(null);
        ProductDomainService.validateForPublish(product, category, templates);
        expect(ErrorCode.PARAM_ERROR,
                () -> ProductDomainService.validateForOnShelf(product, category, templates));
    }

    @Test
    void shouldRejectAllDisabledSkusAndKeepDraft() {
        sku.setStatus(0);
        expect(ErrorCode.PARAM_ERROR,
                () -> ProductDomainService.validateForPublish(product, category, templates));
        expect(ErrorCode.PARAM_ERROR,
                () -> ProductDomainService.validateForOnShelf(product, category, templates));
        assertEquals(ProductStatus.DRAFT, product.getStatus());
    }

    @Test
    void shouldAllowEnabledZeroStockSkuAlongsideDisabledOne() {
        Sku disabled = new Sku();
        disabled.setStatus(0);
        disabled.setPrice(Price.of(9000L));
        disabled.setStock(Stock.of(10));
        sku.setStock(Stock.of(0));
        product.setSkus(List.of(disabled, sku));
        ProductDomainService.validateForOnShelf(product, category, templates);
    }

    @Test
    void shouldRequirePositiveDeduction() {
        expect(ErrorCode.PARAM_ERROR, () -> ProductDomainService.validateDeductQuantity(null));
        expect(ErrorCode.PARAM_ERROR, () -> ProductDomainService.validateDeductQuantity(0));
        expect(ErrorCode.PARAM_ERROR, () -> ProductDomainService.validateDeductQuantity(-1));
        ProductDomainService.validateDeductQuantity(1);
    }
}
