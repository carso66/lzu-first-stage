package com.xingyun.training.product.infrastructure.db.converter;

import com.xingyun.training.product.common.enums.product.CommonStatusEnum;
import com.xingyun.training.product.common.exception.BizException;
import com.xingyun.training.product.common.exception.ProductServiceErrorCode;
import com.xingyun.training.product.domain.aggregate.product.entity.Sku;
import com.xingyun.training.product.domain.aggregate.product.valueobject.Price;
import com.xingyun.training.product.domain.aggregate.product.valueobject.Stock;
import com.xingyun.training.product.infrastructure.db.entity.SkuPO;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * <p> @description 单元测试：SkuPOConverterTest，验证 Price/Stock 值对象与状态往返转换。
 *
 * @author : 李松岩
 * @date : 2026-12-17
 **/
class SkuPOConverterTest {

    private static final long SKU_ID = 1001L;
    private static final long PRODUCT_ID = 100L;
    private static final long PRICE_CENTS = 9900L;
    private static final int STOCK_QTY = 0;
    private static final long CREATED_AT = 1700000000000L;
    private static final long UPDATED_AT = 1700000001000L;
    private static final int VERSION = 0;

    @Test
    void shouldReturnNullWhenInputIsNull() {
        // Arrange
        SkuPO nullPo = null;
        Sku nullDomain = null;

        // Act
        Sku domain = SkuPOConverter.INSTANCE.toDomain(nullPo);
        SkuPO po = SkuPOConverter.INSTANCE.toPO(nullDomain);

        // Assert
        assertNull(domain);
        assertNull(po);
    }

    @Test
    void shouldRoundTripSkuWithPriceAndStockValueObjects() {
        // Arrange
        Sku source = new Sku();
        source.setId(SKU_ID);
        source.setProductId(PRODUCT_ID);
        source.setSpec("白色 M 码");
        source.setPrice(Price.of(PRICE_CENTS));
        source.setStock(Stock.of(STOCK_QTY));
        source.setStatus(CommonStatusEnum.ENABLED);
        source.setCreatedAt(CREATED_AT);
        source.setUpdatedAt(UPDATED_AT);
        source.setVersion(VERSION);

        // Act
        SkuPO po = SkuPOConverter.INSTANCE.toPO(source);
        Sku target = SkuPOConverter.INSTANCE.toDomain(po);

        // Assert
        assertNotNull(po);
        assertEquals(SKU_ID, po.getId());
        assertEquals(PRODUCT_ID, po.getProductId());
        assertEquals("白色 M 码", po.getSpec());
        assertEquals(PRICE_CENTS, po.getPrice());
        assertEquals(STOCK_QTY, po.getStock());
        assertEquals(CommonStatusEnum.ENABLED.getCode(), po.getStatus());

        assertNotNull(target);
        assertEquals(source, target);
        assertEquals(PRICE_CENTS, target.getPrice().getCents());
        assertEquals(STOCK_QTY, target.getStock().getQuantity());
    }

    @Test
    void shouldHandleNullValueObjectsAndStatus() {
        // Arrange
        Sku domain = new Sku();
        domain.setId(SKU_ID);
        domain.setSpec("默认规格");

        SkuPO po = new SkuPO();
        po.setId(SKU_ID);
        po.setSpec("默认规格");

        // Act
        SkuPO convertedPo = SkuPOConverter.INSTANCE.toPO(domain);
        Sku convertedDomain = SkuPOConverter.INSTANCE.toDomain(po);

        // Assert
        assertNotNull(convertedPo);
        assertNull(convertedPo.getPrice());
        assertNull(convertedPo.getStock());
        assertNull(convertedPo.getStatus());

        assertNotNull(convertedDomain);
        assertNull(convertedDomain.getPrice());
        assertNull(convertedDomain.getStock());
        assertNull(convertedDomain.getStatus());
    }

    @Test
    void shouldRejectInvalidPriceOrStockInPO() {
        // Arrange
        SkuPO zeroPricePo = new SkuPO();
        zeroPricePo.setId(SKU_ID);
        zeroPricePo.setPrice(0L);

        SkuPO negativeStockPo = new SkuPO();
        negativeStockPo.setId(SKU_ID);
        negativeStockPo.setStock(-1);

        // Act
        BizException priceEx = assertThrows(BizException.class,
                () -> SkuPOConverter.INSTANCE.toDomain(zeroPricePo));
        BizException stockEx = assertThrows(BizException.class,
                () -> SkuPOConverter.INSTANCE.toDomain(negativeStockPo));

        // Assert
        assertEquals(ProductServiceErrorCode.PARAM_ERROR.getCode(), priceEx.getCode());
        assertEquals(ProductServiceErrorCode.PARAM_ERROR.getCode(), stockEx.getCode());
    }
}
