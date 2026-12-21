package com.xingyun.training.product.infrastructure.db.converter;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.model.product.Product;
import com.xingyun.training.product.domain.model.product.Sku;
import com.xingyun.training.product.infrastructure.db.entity.ProductPO;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ProductPOConverterTest {

    private final ProductPOConverter converter = ProductPOConverter.INSTANCE;

    @Test
    void shouldWriteProductColumnsOnly() throws Exception {
        // Arrange
        Product product = new Product();
        product.setId(8L);
        product.setName("纯棉短袖");
        product.setCategoryId(3L);
        product.setStatus(ProductStatus.ON);
        product.setAttributes(Map.of("颜色", "红色", "尺码", "M"));
        product.setSkus(List.of(new Sku()));
        product.setCreatedAt(1000L);
        product.setUpdatedAt(2000L);
        product.setVersion(2);

        // Act
        ProductPO po = converter.toPO(product);
        Product restored = converter.toDomain(po);

        // Assert：JSON 对象的键顺序不影响含义，按结构比较。
        assertEquals(8L, po.getId());
        assertEquals("纯棉短袖", po.getName());
        assertEquals(3L, po.getCategoryId());
        assertEquals("ON", po.getStatus());
        assertEquals(1000L, po.getCreatedAt());
        assertEquals(2000L, po.getUpdatedAt());
        assertEquals(2, po.getVersion());
        ObjectMapper json = new ObjectMapper();
        assertEquals(json.readTree("{\"尺码\":\"M\",\"颜色\":\"红色\"}"),
                json.readTree(po.getAttributes()));
        assertEquals(product.getAttributes(), restored.getAttributes());
        assertEquals(product.getId(), restored.getId());
        assertEquals(product.getName(), restored.getName());
        assertEquals(product.getCategoryId(), restored.getCategoryId());
        assertEquals(product.getStatus(), restored.getStatus());
        assertEquals(product.getCreatedAt(), restored.getCreatedAt());
        assertEquals(product.getUpdatedAt(), restored.getUpdatedAt());
        assertEquals(product.getVersion(), restored.getVersion());
        assertNull(restored.getSkus()); // sku 表由后续的领域门面另查。
        assertEquals(1, product.getSkus().size()); // 原商品不被转换器修改。
    }

    @Test
    void shouldReadStoredAttributesAndAllStatuses() {
        ProductPO po = new ProductPO();
        po.setAttributes("{\"面料\":\"棉\"}");

        for (ProductStatus status : ProductStatus.values()) {
            po.setStatus(status.name());
            Product product = converter.toDomain(po);

            assertEquals(status, product.getStatus());
            assertEquals(Map.of("面料", "棉"), product.getAttributes());
            assertEquals(status.name(), converter.toPO(product).getStatus());
        }
    }

    @Test
    void shouldDistinguishEmptyMapFromNull() {
        Product product = new Product();
        product.setAttributes(Map.of());

        ProductPO po = converter.toPO(product);

        assertEquals("{}", po.getAttributes());
        assertEquals(Map.of(), converter.toDomain(po).getAttributes());
    }

    @Test
    void shouldPreserveNullFields() {
        ProductPO po = converter.toPO(new Product());
        Product product = converter.toDomain(new ProductPO());

        assertNull(po.getStatus());
        assertNull(po.getAttributes());
        assertNull(product.getStatus());
        assertNull(product.getAttributes());
    }

    @Test
    void shouldRejectMalformedJson() {
        ProductPO po = new ProductPO();
        po.setAttributes("{broken");

        BizException error = assertThrows(BizException.class, () -> converter.toDomain(po));

        assertEquals(ErrorCode.INTERNAL_ERROR.getCode(), error.getCode());
        assertNotNull(error.getCause());
    }

    @Test
    void shouldRejectTrailingJsonObject() {
        ProductPO po = new ProductPO();
        po.setAttributes("{} {}");

        BizException error = assertThrows(BizException.class, () -> converter.toDomain(po));

        assertEquals(ErrorCode.INTERNAL_ERROR.getCode(), error.getCode());
        assertInstanceOf(JsonProcessingException.class, error.getCause());
    }

    @Test
    void shouldKeepCauseWhenAttributeKeyCannotBeWritten() {
        // HashMap 允许 null 键，JSON 对象的键必须是字符串。
        Map<String, String> attributes = new HashMap<>();
        attributes.put(null, "棉");
        Product product = new Product();
        product.setAttributes(attributes);

        BizException error = assertThrows(BizException.class, () -> converter.toPO(product));

        assertEquals(ErrorCode.INTERNAL_ERROR.getCode(), error.getCode());
        assertInstanceOf(JsonProcessingException.class, error.getCause());
    }

    @Test
    void shouldRejectUnknownProductStatus() {
        ProductPO po = new ProductPO();
        po.setStatus("UNKNOWN");

        BizException error = assertThrows(BizException.class, () -> converter.toDomain(po));

        assertEquals(ErrorCode.INTERNAL_ERROR.getCode(), error.getCode());
    }

    @Test
    void shouldReturnNullForNullObjects() {
        assertNull(converter.toPO(null));
        assertNull(converter.toDomain(null));
    }
}
