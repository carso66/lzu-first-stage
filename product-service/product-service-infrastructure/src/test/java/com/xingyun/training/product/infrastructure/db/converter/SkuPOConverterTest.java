package com.xingyun.training.product.infrastructure.db.converter;

import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.valueobject.Price;
import com.xingyun.training.product.domain.aggregate.product.valueobject.Stock;
import com.xingyun.training.product.infrastructure.db.entity.SkuPO;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * <p> @description 单元测试：SkuPOConverter 的价格/库存值对象与基础类型互转。
 *
 * @author : 训练项目组
 * @date : 2026-12-16
 **/
class SkuPOConverterTest {

    @Test
    void toPOFlattensValueObjects() {
        // Arrange
        Sku sku = new Sku();
        sku.setSpec("颜色:白;尺码:M");
        sku.setPrice(Price.of(9900L));
        sku.setStock(Stock.of(10));
        sku.setStatus(1);

        // Act
        SkuPO po = SkuPOConverter.INSTANCE.toPO(sku);

        // Assert
        assertEquals(9900L, po.getPrice());
        assertEquals(10, po.getStock());
        assertEquals("颜色:白;尺码:M", po.getSpec());
    }

    @Test
    void toDomainRebuildsValueObjects() {
        // Arrange
        SkuPO po = new SkuPO();
        po.setPrice(1990L);
        po.setStock(0);

        // Act
        Sku sku = SkuPOConverter.INSTANCE.toDomain(po);

        // Assert
        assertEquals(1990L, sku.getPrice().getValue());
        assertEquals(0, sku.getStock().getValue());
    }

    @Test
    void nullValueObjectsStayNull() {
        // Act & Assert
        assertNull(SkuPOConverter.INSTANCE.fromPrice(null));
        assertNull(SkuPOConverter.INSTANCE.toPrice(null));
        assertNull(SkuPOConverter.INSTANCE.fromStock(null));
        assertNull(SkuPOConverter.INSTANCE.toStock(null));
        assertNull(SkuPOConverter.INSTANCE.toPO(null));
    }

    @Test
    void illegalPriceInDatabaseFailsFast() {
        // Act
        BizException exception = assertThrows(BizException.class, () -> SkuPOConverter.INSTANCE.toPrice(0L));

        // Assert
        assertEquals(ProductServiceErrorCode.PRICE_INVALID.getCode(), exception.getCode());
    }
}
