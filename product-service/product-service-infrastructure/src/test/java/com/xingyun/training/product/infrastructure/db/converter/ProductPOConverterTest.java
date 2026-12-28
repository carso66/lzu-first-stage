package com.xingyun.training.product.infrastructure.db.converter;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.model.product.Product;
import com.xingyun.training.product.infrastructure.db.entity.ProductPO;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** 检查商品表字段、属性 JSON 和商品状态的双向转换。 */
class ProductPOConverterTest {

    private final ProductPOConverter converter = ProductPOConverter.INSTANCE;

    @Test
    void toPOCopiesProductFieldsAndSerializesStatusAndAttributes() {
        // Arrange
        Product product = new Product();
        product.setId(8L);
        product.setName("短袖");
        product.setCategoryId(5L);
        product.setStatus(ProductStatus.DRAFT);
        product.setAttributes(Map.of("面料", "纯棉,\"柔软\""));
        product.setCreatedAt(1000L);
        product.setUpdatedAt(2000L);
        product.setVersion(3);

        // Act
        ProductPO po = converter.toPO(product);

        // Assert
        assertEquals(8L, po.getId());
        assertEquals("短袖", po.getName());
        assertEquals(5L, po.getCategoryId());
        assertEquals("DRAFT", po.getStatus());
        assertEquals("{\"面料\":\"纯棉,\\\"柔软\\\"\"}", po.getAttributes());
        assertEquals(1000L, po.getCreatedAt());
        assertEquals(2000L, po.getUpdatedAt());
        assertEquals(3, po.getVersion());
    }

    @Test
    void toDomainRestoresStatusAndAttributesFromProductRow() {
        // Arrange
        ProductPO po = new ProductPO();
        po.setId(9L);
        po.setName("短袖");
        po.setCategoryId(4L);
        po.setStatus("ON");
        po.setAttributes("{\"面料\":\"纯棉,\\\"柔软\\\"\",\"产地\":\"兰州\"}");
        po.setCreatedAt(1000L);
        po.setUpdatedAt(2000L);
        po.setVersion(4);

        // Act
        Product product = converter.toDomain(po);

        // Assert
        assertEquals(9L, product.getId());
        assertEquals("短袖", product.getName());
        assertEquals(4L, product.getCategoryId());
        assertEquals(ProductStatus.ON, product.getStatus());
        assertEquals(Map.of("面料", "纯棉,\"柔软\"", "产地", "兰州"), product.getAttributes());
        assertEquals(1000L, product.getCreatedAt());
        assertEquals(2000L, product.getUpdatedAt());
        assertEquals(4, product.getVersion());
        assertNull(product.getSkus());
    }

    @Test
    void preservesNullObjects() {
        // Arrange
        Product product = null;
        ProductPO po = null;

        // Act
        ProductPO convertedPO = converter.toPO(product);
        Product convertedProduct = converter.toDomain(po);

        // Assert
        assertNull(convertedPO);
        assertNull(convertedProduct);
    }

    @Test
    void preservesNullAttributesAndStatus() {
        // Arrange
        Product product = new Product();
        ProductPO po = new ProductPO();

        // Act
        ProductPO convertedPO = converter.toPO(product);
        Product convertedProduct = converter.toDomain(po);

        // Assert
        assertNull(convertedPO.getAttributes());
        assertNull(convertedPO.getStatus());
        assertNull(convertedProduct.getAttributes());
        assertNull(convertedProduct.getStatus());
    }

    @Test
    void emptyAttributesRoundTripUsesEmptyJsonObject() {
        // Arrange
        Product product = new Product();
        product.setAttributes(Map.of());
        product.setStatus(ProductStatus.OFF);

        // Act
        ProductPO po = converter.toPO(product);
        Product restored = converter.toDomain(po);

        // Assert
        assertEquals("{}", po.getAttributes());
        assertEquals("OFF", po.getStatus());
        assertEquals(Map.of(), restored.getAttributes());
        assertEquals(ProductStatus.OFF, restored.getStatus());
    }

    @Test
    void rejectsUnknownStoredProductStatus() {
        // Arrange
        ProductPO po = new ProductPO();
        po.setStatus("UNKNOWN");

        // Act
        BizException error = assertThrows(BizException.class, () -> converter.toDomain(po));

        // Assert
        assertEquals(ErrorCode.INTERNAL_ERROR.getCode(), error.getCode());
    }

    @Test
    void rejectsAttributeJsonWithWrongShape() {
        // Arrange
        ProductPO po = new ProductPO();
        po.setAttributes("[\"纯棉\"]");

        // Act
        BizException error = assertThrows(BizException.class, () -> converter.toDomain(po));

        // Assert
        assertEquals(ErrorCode.INTERNAL_ERROR.getCode(), error.getCode());
    }
}
