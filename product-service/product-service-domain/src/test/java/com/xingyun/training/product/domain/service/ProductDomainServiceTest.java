package com.xingyun.training.product.domain.service;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.domain.model.attribute.AttributeTemplate;
import com.xingyun.training.product.domain.model.category.Category;
import com.xingyun.training.product.domain.model.product.Product;
import com.xingyun.training.product.domain.model.product.Sku;
import com.xingyun.training.product.domain.model.product.valueobject.Price;
import com.xingyun.training.product.domain.model.product.valueobject.Stock;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProductDomainServiceTest {
    @Test
    void requiresLatestCategoryAttributesOnBothPublishAndOnShelf() {
        Category category = new Category();
        category.setStatus(CommonStatus.ENABLED);
        AttributeTemplate template = new AttributeTemplate();
        template.setName("颜色");
        template.setRequired(true);
        template.setOptions(List.of("黑"));
        Product product = new Product();
        product.setAttributes(Map.of("颜色", " "));

        assertError(() -> ProductDomainService.checkPublish(product, category, List.of(template)),
                ErrorCode.ATTRIBUTE_REQUIRED);
        assertError(() -> ProductDomainService.checkOnShelf(product, category, List.of(template)),
                ErrorCode.ATTRIBUTE_REQUIRED);
    }

    @Test
    void acceptsAnEnabledSkuWithZeroStockForOnShelfAndValuesRejectInvalidNumbers() {
        Category category = new Category();
        category.setStatus(CommonStatus.ENABLED);
        Sku sku = new Sku();
        sku.setStatus(CommonStatus.ENABLED.getCode());
        sku.setStock(new Stock(0));
        Product product = new Product();
        product.setSkus(List.of(sku));

        assertThatCode(() -> ProductDomainService.checkOnShelf(product, category, List.of()))
                .doesNotThrowAnyException();
        assertError(() -> new Price(0L), ErrorCode.PARAM_ERROR);
        assertError(() -> new Stock(-1), ErrorCode.PARAM_ERROR);
    }

    private void assertError(Runnable action, ErrorCode expected) {
        assertThatThrownBy(action::run).isInstanceOfSatisfying(BizException.class,
                failure -> assertThat(failure.getCode()).isEqualTo(expected.getCode()));
    }
}
