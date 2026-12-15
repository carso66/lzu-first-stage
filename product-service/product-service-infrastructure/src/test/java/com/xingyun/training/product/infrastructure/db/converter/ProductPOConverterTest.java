package com.xingyun.training.product.infrastructure.db.converter;

import com.xingyun.training.product.domain.aggregate.product.root.Product;
import com.xingyun.training.product.infrastructure.db.entity.ProductPO;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * <p> @description 单元测试：ProductPOConverter 的属性字典 JSON 与 SKU 装配边界。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
class ProductPOConverterTest {

    @Test
    void attributesMapIsSerializedToJson() {
        // Arrange
        Product product = new Product();
        product.setName("纯棉短袖");
        product.setAttributes(Map.of("颜色", "白"));

        // Act
        ProductPO po = ProductPOConverter.INSTANCE.toPO(product);

        // Assert
        assertEquals("{\"颜色\":\"白\"}", po.getAttributes());
    }

    @Test
    void jsonIsDeserializedBackToMap() {
        // Arrange
        ProductPO po = new ProductPO();
        po.setName("纯棉短袖");
        po.setAttributes("{\"颜色\":\"黑\"}");

        // Act
        Product product = ProductPOConverter.INSTANCE.toDomain(po);

        // Assert
        assertEquals("黑", product.getAttributes().get("颜色"));
        assertTrue(product.getSkus() == null || product.getSkus().isEmpty());
    }

    @Test
    void nullAttributesStayNull() {
        // Act & Assert
        assertNull(ProductPOConverter.INSTANCE.fromAttributes(null));
        assertNull(ProductPOConverter.INSTANCE.toAttributes(null));
        assertNull(ProductPOConverter.INSTANCE.toAttributes("   "));
        assertNull(ProductPOConverter.INSTANCE.toPO(null));
        assertNull(ProductPOConverter.INSTANCE.toDomain(null));
    }
}
