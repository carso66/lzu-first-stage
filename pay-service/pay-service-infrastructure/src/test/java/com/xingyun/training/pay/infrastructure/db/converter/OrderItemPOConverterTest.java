package com.xingyun.training.pay.infrastructure.db.converter;

import com.xingyun.training.pay.domain.aggregate.order.entity.OrderItem;
import com.xingyun.training.pay.infrastructure.db.entity.OrderItemPO;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * <p> @description 订单明细实体与订单明细表 PO 转换器单元测试。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
class OrderItemPOConverterTest {

    @Test
    void toPO_shouldMapAllFields() {
        OrderItem item = new OrderItem();
        item.setId(1L);
        item.setOrderNo("O001");
        item.setSkuId(200L);
        item.setProductName("iPhone 15");
        item.setPrice(5000L);
        item.setQuantity(1);
        item.setAmount(5000L);
        item.setCreatedAt(1000L);
        item.setUpdatedAt(2000L);
        item.setVersion(0);

        OrderItemPO po = OrderItemPOConverter.INSTANCE.toPO(item);

        assertEquals(1L, po.getId());
        assertEquals("O001", po.getOrderNo());
        assertEquals(200L, po.getSkuId());
        assertEquals("iPhone 15", po.getProductName());
        assertEquals(5000L, po.getPrice());
        assertEquals(1, po.getQuantity());
        assertEquals(5000L, po.getAmount());
        assertEquals(1000L, po.getCreatedAt());
        assertEquals(2000L, po.getUpdatedAt());
        assertEquals(0, po.getVersion());
    }

    @Test
    void toPO_shouldReturnNullWhenInputNull() {
        assertNull(OrderItemPOConverter.INSTANCE.toPO(null));
    }

    @Test
    void toDomain_shouldMapAllFields() {
        OrderItemPO po = new OrderItemPO();
        po.setId(1L);
        po.setOrderNo("O001");
        po.setSkuId(200L);
        po.setProductName("iPhone 15");
        po.setPrice(5000L);
        po.setQuantity(1);
        po.setAmount(5000L);
        po.setCreatedAt(1000L);
        po.setUpdatedAt(2000L);
        po.setVersion(1);

        OrderItem item = OrderItemPOConverter.INSTANCE.toDomain(po);

        assertEquals(1L, item.getId());
        assertEquals("O001", item.getOrderNo());
        assertEquals(200L, item.getSkuId());
        assertEquals("iPhone 15", item.getProductName());
        assertEquals(5000L, item.getPrice());
        assertEquals(1, item.getQuantity());
        assertEquals(5000L, item.getAmount());
        assertEquals(1000L, item.getCreatedAt());
        assertEquals(2000L, item.getUpdatedAt());
        assertEquals(1, item.getVersion());
    }

    @Test
    void toDomain_shouldReturnNullWhenInputNull() {
        assertNull(OrderItemPOConverter.INSTANCE.toDomain(null));
    }
}
