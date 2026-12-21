package com.xingyun.training.product.infrastructure.db.converter;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.ProductStatus;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.root.Product;
import com.xingyun.training.product.domain.service.ProductDomainService;
import com.xingyun.training.product.infrastructure.db.entity.ProductPO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 运行真实静态 MapStruct/JSON 转换，验证完整字段和损坏数据，不 Mock 转换器。
 *
 * @author 训练项目组
 * @date 2026-12-21
 */
class ProductPOConverterTest {
    /** 商品所有生命周期状态均精确往返，不丢真实卖家和元数据。 */
    @ParameterizedTest
    @EnumSource(ProductStatus.class)
    void roundTripsAllMainFieldsWithoutPersistingSkus(ProductStatus status) {
        // Arrange：卖家编号与其他编号刻意不同。
        Product product = new Product();
        product.setId(70L);
        product.setName("商品");
        product.setCategoryId(30L);
        product.setSellerId(200L);
        product.setStatus(status);
        product.setAttributes(Map.of("面料", "棉"));
        Sku sku = ProductDomainService.createSku(null, 1L, 1, 1);
        product.setSkus(List.of(sku));
        product.setCreatedAt(1000L);
        product.setUpdatedAt(2000L);
        product.setVersion(3);

        // Act：主表转换有意不带 SKU，不能靠此冒充完整聚合读取。
        ProductPO po = ProductPOConverter.INSTANCE.toPO(product);
        Product restored = ProductPOConverter.INSTANCE.toDomain(po);

        // Assert：每一个落库字段单独断言，防止两个方向一起漏字段而假通过。
        assertEquals(70L, po.getId());
        assertEquals("商品", po.getName());
        assertEquals(30L, po.getCategoryId());
        assertEquals(200L, po.getSellerId());
        assertEquals(status.name(), po.getStatus());
        assertEquals("{\"面料\":\"棉\"}", po.getAttributes());
        assertEquals(1000L, po.getCreatedAt());
        assertEquals(2000L, po.getUpdatedAt());
        assertEquals(3, po.getVersion());
        Product expected = new Product();
        expected.setId(70L);
        expected.setName("商品");
        expected.setCategoryId(30L);
        expected.setSellerId(200L);
        expected.setStatus(status);
        expected.setAttributes(Map.of("面料", "棉"));
        expected.setSkus(List.of());
        expected.setCreatedAt(1000L);
        expected.setUpdatedAt(2000L);
        expected.setVersion(3);
        assertEquals(expected, restored);
        assertEquals(List.of(sku), product.getSkus());
    }

    /** null 对象不生成虚构商品，也不会执行 AfterMapping。 */
    @Test
    void preservesNullObjects() {
        // Arrange / Act / Assert
        assertNull(ProductPOConverter.INSTANCE.toPO(null));
        assertNull(ProductPOConverter.INSTANCE.toDomain(null));
    }

    /** null 映射写入 {}，SQL NULL 读为空对象，且每次返回独立可变集合。 */
    @Test
    void normalizesMissingAttributesWithoutSharingMapsOrSkuLists() {
        // Arrange
        Product product = new Product();
        product.setStatus(ProductStatus.DRAFT);
        ProductPO po = validPO();
        po.setAttributes(null);

        // Act
        ProductPO written = ProductPOConverter.INSTANCE.toPO(product);
        Product first = ProductPOConverter.INSTANCE.toDomain(po);
        Product second = ProductPOConverter.INSTANCE.toDomain(po);
        first.getAttributes().put("独立", "值");
        first.getSkus().add(ProductDomainService.createSku(null, 0L, 0, 1));

        // Assert
        assertEquals("{}", written.getAttributes());
        assertTrue(second.getAttributes().isEmpty());
        assertTrue(second.getSkus().isEmpty());
        assertNotSame(first.getAttributes(), second.getAttributes());
        assertEquals("{}", ProductAttributesJsonConverter.toJson(Map.of()));
        assertTrue(ProductAttributesJsonConverter.fromJson(" { } ").isEmpty());
    }

    /** 标准库负责转义；选填 null/空白保留，不额外校验或更改业务属性。 */
    @Test
    void roundTripsSpecialKeysAndValuesExactly() {
        // Arrange
        Map<String, String> attributes = new LinkedHashMap<>();
        attributes.put("引\"号", "中文");
        attributes.put("反\\斜线", "换\n行");
        attributes.put("", "");
        attributes.put("空白", "  ");
        attributes.put("未填", null);
        Map<String, String> before = new HashMap<>(attributes);

        // Act
        String json = ProductAttributesJsonConverter.toJson(attributes);
        Map<String, String> restored = ProductAttributesJsonConverter.fromJson(json);

        // Assert
        assertEquals(before, restored);
        assertEquals(before, attributes);
        assertNotSame(attributes, restored);
    }

    /** SQL NULL 以外的损坏 JSON 或不符合 Map<String,String> 的值一律明确报 500。 */
    @ParameterizedTest
    @ValueSource(strings = {"", " ", "null", "[]", "1", "true", "\"text\"", "{", "{\"a\":}",
            "{\"a\":1}", "{\"a\":true}", "{\"a\":[]}", "{\"a\":{}}", "{} {}", "{} trailing",
            "{\"a\":\"first\",\"a\":\"second\"}"})
    void rejectsInvalidStoredAttributes(String json) {
        // Arrange
        ProductPO po = validPO();
        po.setAttributes(json);
        // Act
        BizException exception = assertThrows(BizException.class, () -> ProductPOConverter.INSTANCE.toDomain(po));
        // Assert
        assertEquals(ErrorCode.INTERNAL_ERROR.getCode(), exception.getCode());
    }

    /** 坏状态不是客户端参数错误，也不能回落成草稿。 */
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"draft", "UNKNOWN", " ON "})
    void rejectsInvalidStoredStatus(String status) {
        // Arrange
        ProductPO po = validPO();
        po.setStatus(status);
        // Act
        BizException exception = assertThrows(BizException.class, () -> ProductPOConverter.INSTANCE.toDomain(po));
        // Assert
        assertEquals(ErrorCode.INTERNAL_ERROR.getCode(), exception.getCode());
    }

    /** 写入也不允许借数据库默认状态掩盖不完整的内部对象。 */
    @Test
    void rejectsMissingDomainStatus() {
        // Arrange / Act
        BizException exception = assertThrows(BizException.class,
                () -> ProductPOConverter.INSTANCE.toPO(new Product()));
        // Assert
        assertEquals(ErrorCode.INTERNAL_ERROR.getCode(), exception.getCode());
    }

    /** JSON 对象无法表示 null 字段名，编码失败也不能泄露原数据或抛裸 Jackson 异常。 */
    @Test
    void mapsEncodingFailureToSafeInternalError() {
        // Arrange
        Map<String, String> attributes = new HashMap<>();
        attributes.put(null, "不应出现在错误消息里的值");
        // Act
        BizException exception = assertThrows(BizException.class,
                () -> ProductAttributesJsonConverter.toJson(attributes));
        // Assert
        assertEquals(ErrorCode.INTERNAL_ERROR.getCode(), exception.getCode());
        assertEquals(ErrorCode.INTERNAL_ERROR.getMessage(), exception.getMessage());
        assertNull(exception.getCause());
    }

    private ProductPO validPO() {
        ProductPO po = new ProductPO();
        po.setStatus("DRAFT");
        po.setAttributes("{}");
        return po;
    }
}
