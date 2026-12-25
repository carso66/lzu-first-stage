package com.xingyun.training.pay.infrastructure.db.converter;

import com.xingyun.training.pay.domain.aggregate.order.entity.OrderItem;
import com.xingyun.training.pay.infrastructure.db.entity.OrderItemPO;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * <p> @description 验证成交快照及明细审计字段的双向转换。
 *
 * @author : 李松岩
 * @date : 2026-12-24
 **/
class OrderItemPOConverterTest {

    @Test
    void shouldRoundTripSnapshotFields() {
        // Arrange
        OrderItem item = new OrderItem();
        item.setId(12L);
        item.setSkuId(101L);
        item.setProductName("商品快照");
        item.setPrice(1500L);
        item.setQuantity(3);
        item.setAmount(4500L);
        item.setCreatedAt(1000L);
        item.setUpdatedAt(2000L);
        item.setVersion(2);
        OrderItemPOConverter converter = OrderItemPOConverter.INSTANCE;

        // Act
        OrderItemPO po = converter.toPO(item);
        OrderItem restored = converter.toDomain(po);

        // Assert
        assertEquals(item, restored);
        assertEquals(101L, po.getSkuId());
        assertEquals("商品快照", po.getProductName());
        assertEquals(1500L, po.getPrice());
        assertNull(po.getOrderNo());
    }

    @Test
    void shouldReturnNullForNullInputs() {
        // Arrange
        OrderItemPOConverter converter = OrderItemPOConverter.INSTANCE;

        // Act
        OrderItemPO po = converter.toPO(null);
        OrderItem item = converter.toDomain(null);

        // Assert
        assertNull(po);
        assertNull(item);
    }
}
