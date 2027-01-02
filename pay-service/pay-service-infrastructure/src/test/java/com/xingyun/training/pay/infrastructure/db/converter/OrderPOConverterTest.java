package com.xingyun.training.pay.infrastructure.db.converter;

import com.xingyun.training.pay.common.enums.order.OrderStatus;
import com.xingyun.training.pay.domain.aggregate.order.root.Order;
import com.xingyun.training.pay.infrastructure.db.entity.OrderPO;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * <p> @description 订单聚合根与订单表 PO 转换器单元测试。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
class OrderPOConverterTest {

    @Test
    void toPO_shouldMapAllFields() {
        Order order = new Order();
        order.setId(1L);
        order.setOrderNo("O001");
        order.setBuyerId(100L);
        order.setStatus(OrderStatus.CREATED);
        order.setAmount(5000L);
        order.setCreatedAt(1000L);
        order.setUpdatedAt(2000L);
        order.setVersion(0);

        OrderPO po = OrderPOConverter.INSTANCE.toPO(order);

        assertEquals(1L, po.getId());
        assertEquals("O001", po.getOrderNo());
        assertEquals(100L, po.getBuyerId());
        assertEquals("CREATED", po.getStatus());
        assertEquals(5000L, po.getAmount());
        assertEquals(1000L, po.getCreatedAt());
        assertEquals(2000L, po.getUpdatedAt());
        assertEquals(0, po.getVersion());
    }

    @Test
    void toPO_shouldMapNullStatusToNull() {
        Order order = new Order();
        order.setStatus(null);

        OrderPO po = OrderPOConverter.INSTANCE.toPO(order);

        assertNull(po.getStatus());
    }

    @Test
    void toPO_shouldReturnNullWhenInputNull() {
        assertNull(OrderPOConverter.INSTANCE.toPO(null));
    }

    @Test
    void toDomain_shouldMapAllFields() {
        OrderPO po = new OrderPO();
        po.setId(1L);
        po.setOrderNo("O001");
        po.setBuyerId(100L);
        po.setStatus("PAID");
        po.setAmount(5000L);
        po.setCreatedAt(1000L);
        po.setUpdatedAt(2000L);
        po.setVersion(1);

        Order order = OrderPOConverter.INSTANCE.toDomain(po);

        assertEquals(1L, order.getId());
        assertEquals("O001", order.getOrderNo());
        assertEquals(100L, order.getBuyerId());
        assertEquals(OrderStatus.PAID, order.getStatus());
        assertEquals(5000L, order.getAmount());
        assertEquals(1000L, order.getCreatedAt());
        assertEquals(2000L, order.getUpdatedAt());
        assertEquals(1, order.getVersion());
    }

    @Test
    void toDomain_shouldMapNullStatusToNull() {
        OrderPO po = new OrderPO();
        po.setStatus(null);

        Order order = OrderPOConverter.INSTANCE.toDomain(po);

        assertNull(order.getStatus());
    }

    @Test
    void toDomain_shouldReturnNullWhenInputNull() {
        assertNull(OrderPOConverter.INSTANCE.toDomain(null));
    }
}
