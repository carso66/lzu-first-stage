package com.xingyun.training.product.infrastructure.db.converter;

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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ProductPOConverterTest {
    @Test
    void convertersHandleNullAndRoundTripDomainValues() {
        // Arrange
        Category category = new Category();
        category.setStatus(CommonStatus.ENABLED);
        AttributeTemplate template = new AttributeTemplate();
        template.setOptions(List.of("红", "蓝"));
        template.setRequired(true);
        template.setSkuDimension(true);
        Product product = new Product();
        product.setStatus(ProductStatus.DRAFT);
        product.setAttributes(Map.of("材质", "棉"));
        Sku sku = new Sku();
        sku.setPrice(new Price(9900));
        sku.setStock(new Stock(1));

        // Act
        Category restoredCategory = CategoryPOConverter.INSTANCE.toDomain(CategoryPOConverter.INSTANCE.toPO(category));
        AttributeTemplate restoredTemplate = AttributeTemplatePOConverter.INSTANCE.toDomain(
                AttributeTemplatePOConverter.INSTANCE.toPO(template));
        Product restoredProduct = ProductPOConverter.INSTANCE.toDomain(ProductPOConverter.INSTANCE.toPO(product));
        Sku restoredSku = SkuPOConverter.INSTANCE.toDomain(SkuPOConverter.INSTANCE.toPO(sku));

        // Assert
        assertNull(CategoryPOConverter.INSTANCE.toDomain(null));
        assertNull(AttributeTemplatePOConverter.INSTANCE.toDomain(null));
        assertNull(ProductPOConverter.INSTANCE.toDomain(null));
        assertNull(SkuPOConverter.INSTANCE.toDomain(null));
        assertEquals(CommonStatus.ENABLED, restoredCategory.getStatus());
        assertEquals(template.getOptions(), restoredTemplate.getOptions());
        assertEquals(template.getRequired(), restoredTemplate.getRequired());
        assertEquals(template.getSkuDimension(), restoredTemplate.getSkuDimension());
        assertEquals(product.getAttributes(), restoredProduct.getAttributes());
        assertEquals(product.getStatus(), restoredProduct.getStatus());
        assertEquals(9900, restoredSku.getPrice().cents());
        assertEquals(1, restoredSku.getStock().quantity());
    }
}
