package com.xingyun.training.product.infrastructure.db.converter;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.model.CommonStatus;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.service.ProductDomainService;
import com.xingyun.training.product.infrastructure.db.entity.SkuPO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * SKU 真实 MapStruct 转换，逐字段和边界验证，不用 Mock 值对象或转换器。
 *
 * @author 训练项目组
 * @date 2026-12-21
 */
class SkuPOConverterTest {
    /** 两种 SKU 状态均能完整往返，零价和零库存也原样保留。 */
    @ParameterizedTest
    @EnumSource(CommonStatus.class)
    void roundTripsAllFields(CommonStatus status) {
        // Arrange
        Sku sku = ProductDomainService.createSku(" 红色/M ", 0L, 0, status.getCode());
        sku.setId(50L);
        sku.setProductId(70L);
        sku.setCreatedAt(1000L);
        sku.setUpdatedAt(2000L);
        sku.setVersion(3);
        // Act
        SkuPO po = SkuPOConverter.INSTANCE.toPO(sku);
        Sku restored = SkuPOConverter.INSTANCE.toDomain(po);
        // Assert
        assertEquals(50L, po.getId());
        assertEquals(70L, po.getProductId());
        assertEquals(" 红色/M ", po.getSpec());
        assertEquals(0L, po.getPrice());
        assertEquals(0, po.getStock());
        assertEquals(status.getCode(), po.getStatus());
        assertEquals(1000L, po.getCreatedAt());
        assertEquals(2000L, po.getUpdatedAt());
        assertEquals(3, po.getVersion());
        assertEquals(sku, restored);
    }

    /** 精确 Long/Integer 最大值不能先经过 double、缩窄或溢出。 */
    @Test
    void keepsMaximumValuesAndNullSpecExactly() {
        // Arrange
        Sku sku = ProductDomainService.createSku(null, Long.MAX_VALUE, Integer.MAX_VALUE, 1);
        // Act
        SkuPO po = SkuPOConverter.INSTANCE.toPO(sku);
        Sku restored = SkuPOConverter.INSTANCE.toDomain(po);
        // Assert
        assertEquals(Long.MAX_VALUE, po.getPrice());
        assertEquals(Integer.MAX_VALUE, po.getStock());
        assertEquals(sku, restored);
        assertNull(restored.getSpec());
    }

    /** null 对象仍是 null，不制造 SKU。 */
    @Test
    void preservesNullObjects() {
        // Arrange / Act / Assert
        assertNull(SkuPOConverter.INSTANCE.toPO(null));
        assertNull(SkuPOConverter.INSTANCE.toDomain(null));
    }

    /** 存储 null/负数在进入值对象工厂前就识别为 500，不误报为 400。 */
    @ParameterizedTest
    @MethodSource("invalidNumbers")
    void rejectsInvalidStoredNumbers(Long price, Integer stock) {
        // Arrange
        SkuPO po = validPO();
        po.setPrice(price);
        po.setStock(stock);
        // Act
        BizException exception = assertThrows(BizException.class, () -> SkuPOConverter.INSTANCE.toDomain(po));
        // Assert
        assertEquals(ErrorCode.INTERNAL_ERROR.getCode(), exception.getCode());
    }

    private static Stream<Arguments> invalidNumbers() {
        return Stream.of(Arguments.of(null, 1), Arguments.of(-1L, 1), Arguments.of(Long.MIN_VALUE, 1),
                Arguments.of(1L, null), Arguments.of(1L, -1), Arguments.of(1L, Integer.MIN_VALUE));
    }

    /** SKU 的必需状态没有 SQL NULL 默认兼容约定，只有 0/1 合法。 */
    @ParameterizedTest
    @NullSource
    @ValueSource(ints = {-1, 2, 127})
    void rejectsInvalidStoredStatus(Integer status) {
        // Arrange
        SkuPO po = validPO();
        po.setStatus(status);
        // Act
        BizException exception = assertThrows(BizException.class, () -> SkuPOConverter.INSTANCE.toDomain(po));
        // Assert
        assertEquals(ErrorCode.INTERNAL_ERROR.getCode(), exception.getCode());
    }

    /** 领域对象虽有 setter，也不能携带缺失值对象或状态静默写入。 */
    @ParameterizedTest
    @ValueSource(strings = {"price", "stock", "status"})
    void rejectsIncompleteDomainObject(String field) {
        // Arrange
        Sku sku = ProductDomainService.createSku(null, 1L, 1, 1);
        switch (field) {
            case "price" -> sku.setPrice(null);
            case "stock" -> sku.setStock(null);
            case "status" -> sku.setStatus(null);
            default -> throw new AssertionError("测试字段错误");
        }
        // Act
        BizException exception = assertThrows(BizException.class, () -> SkuPOConverter.INSTANCE.toPO(sku));
        // Assert
        assertEquals(ErrorCode.INTERNAL_ERROR.getCode(), exception.getCode());
    }

    private SkuPO validPO() {
        SkuPO po = new SkuPO();
        po.setPrice(1L);
        po.setStock(1);
        po.setStatus(1);
        return po;
    }
}
