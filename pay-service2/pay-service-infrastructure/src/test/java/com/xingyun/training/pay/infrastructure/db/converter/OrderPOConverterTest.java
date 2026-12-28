package com.xingyun.training.pay.infrastructure.db.converter;

import com.xingyun.training.pay.common.enums.order.OrderStatusEnum;
import com.xingyun.training.pay.common.enums.order.StockRestoreStatusEnum;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import com.xingyun.training.pay.domain.aggregate.order.root.Order;
import com.xingyun.training.pay.infrastructure.db.entity.OrderPO;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * <p> @description 验证订单主记录字段映射及状态编码解析。
 *
 * @author : 李松岩
 * @date : 2026-12-24
 **/
class OrderPOConverterTest {

    private final OrderPOConverter converter = OrderPOConverter.INSTANCE;

    @Test
    void shouldRoundTripOrderFields() {
        // Arrange
        OrderPO po = new OrderPO();
        po.setId(11L);
        po.setOrderNo("ORD-CONVERTER");
        po.setAccountId(100L);
        po.setBuyerId(23L);
        po.setStatus("CANCELLED");
        po.setAmount(4500L);
        po.setStockRestoreStatus("PENDING");
        po.setCreatedAt(1000L);
        po.setUpdatedAt(2000L);
        po.setVersion(3);

        // Act
        Order order = converter.toDomain(po);
        OrderPO restored = converter.toPO(order);

        // Assert
        assertEquals(OrderStatusEnum.CANCELLED, order.getOrderInfo().getStatus());
        assertEquals(StockRestoreStatusEnum.PENDING, order.getOrderInfo().getStockRestoreStatus());
        assertTrue(order.getItems().isEmpty());
        assertEquals(po, restored);
    }

    @Test
    void shouldHandleNullInputsAndAbsentDomainStates() {
        // Arrange
        Order emptyOrder = new Order();
        Order orderWithoutInfo = new Order();
        orderWithoutInfo.setOrderInfo(null);

        // Act
        OrderPO empty = converter.toPO(emptyOrder);
        OrderPO withoutInfo = converter.toPO(orderWithoutInfo);

        // Assert
        assertNull(converter.toPO(null));
        assertNull(converter.toDomain(null));
        assertNull(converter.toOrderInfo(null));
        assertNull(empty.getStatus());
        assertNull(empty.getStockRestoreStatus());
        assertNull(withoutInfo.getOrderNo());
    }

    @Test
    void shouldRejectInvalidStoredStates() {
        // Arrange
        OrderPO invalidOrderStatus = new OrderPO();
        invalidOrderStatus.setStatus("UNKNOWN");
        invalidOrderStatus.setStockRestoreStatus("NONE");
        OrderPO invalidRestoreStatus = new OrderPO();
        invalidRestoreStatus.setStatus("CREATED");
        invalidRestoreStatus.setStockRestoreStatus("UNKNOWN");

        // Act
        BizException orderError = assertThrows(BizException.class, () -> converter.toDomain(invalidOrderStatus));
        BizException restoreError = assertThrows(BizException.class, () -> converter.toDomain(invalidRestoreStatus));

        // Assert
        assertEquals(PayServiceErrorCode.PARAM_ERROR, orderError.getErrorCode());
        assertEquals(PayServiceErrorCode.PARAM_ERROR, restoreError.getErrorCode());
    }
}
