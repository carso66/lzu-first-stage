package com.xingyun.training.product.infrastructure.db.converter;

import com.xingyun.training.product.common.api.ErrorCode;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.domain.model.product.Sku;
import com.xingyun.training.product.domain.model.product.valueobject.Price;
import com.xingyun.training.product.domain.model.product.valueobject.Stock;
import com.xingyun.training.product.infrastructure.db.entity.SkuPO;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SkuPOConverterTest {

    private final SkuPOConverter converter = SkuPOConverter.INSTANCE;

    @Test
    void shouldWriteCentsAndUnits() {
        // Arrange
        Sku sku = new Sku();
        sku.setId(41L);
        sku.setProductId(8L);
        sku.setSpec("红色-M");
        sku.setPrice(Price.of(9900L));
        sku.setStock(Stock.of(10));
        sku.setStatus(1);
        sku.setCreatedAt(1000L);
        sku.setUpdatedAt(2000L);
        sku.setVersion(2);

        // Act
        SkuPO po = converter.toPO(sku);

        // Assert：9900 分写入数据库仍然是 9900。
        assertEquals(41L, po.getId());
        assertEquals(8L, po.getProductId());
        assertEquals("红色-M", po.getSpec());
        assertEquals(9900L, po.getPrice());
        assertEquals(10, po.getStock());
        assertEquals(1, po.getStatus());
        assertEquals(1000L, po.getCreatedAt());
        assertEquals(2000L, po.getUpdatedAt());
        assertEquals(2, po.getVersion());
        assertEquals(sku, converter.toDomain(po));
    }

    @Test
    void shouldReadOneCentAndZeroStock() {
        SkuPO po = new SkuPO();
        po.setPrice(1L);
        po.setStock(0);

        Sku sku = converter.toDomain(po);

        assertEquals(1L, sku.getPrice().getValue());
        assertEquals(0, sku.getStock().getValue());
    }

    @Test
    void shouldRejectInvalidPrice() {
        SkuPO po = new SkuPO();
        po.setPrice(0L);

        BizException error = assertThrows(BizException.class, () -> converter.toDomain(po));

        assertEquals(ErrorCode.PARAM_ERROR.getCode(), error.getCode());
    }

    @Test
    void shouldRejectNegativeStock() {
        SkuPO po = new SkuPO();
        po.setPrice(9900L);
        po.setStock(-1);

        BizException error = assertThrows(BizException.class, () -> converter.toDomain(po));

        assertEquals(ErrorCode.PARAM_ERROR.getCode(), error.getCode());
    }

    @Test
    void shouldPreserveNullFields() {
        SkuPO po = converter.toPO(new Sku());
        Sku sku = converter.toDomain(new SkuPO());

        assertNull(po.getPrice());
        assertNull(po.getStock());
        assertNull(sku.getPrice());
        assertNull(sku.getStock());
    }

    @Test
    void shouldReturnNullForNullObjects() {
        assertNull(converter.toPO(null));
        assertNull(converter.toDomain(null));
    }
}
