package com.xingyun.training.pay.domain.service;

import com.xingyun.training.pay.common.enums.order.OrderStatusEnum;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import com.xingyun.training.pay.domain.aggregate.order.root.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * <p> @description 订单骨架状态修改的迁移回归及终态保护测试。
 *
 * @author : 李松岩
 * @date : 2026-12-23
 **/
class OrderDomainServiceTest {

    @Test
    void markPaid() {
        // Arrange
        Order order = new Order();
        order.getOrderInfo().setStatus(OrderStatusEnum.CREATED);

        // Act
        OrderDomainService.markPaid(order);

        // Assert
        assertEquals(OrderStatusEnum.PAID, order.getOrderInfo().getStatus());
    }

    @Test
    void cancel() {
        // Arrange
        Order order = new Order();
        order.getOrderInfo().setStatus(OrderStatusEnum.CREATED);

        // Act
        OrderDomainService.cancel(order);

        // Assert
        assertEquals(OrderStatusEnum.CANCELLED, order.getOrderInfo().getStatus());
    }

    @ParameterizedTest
    @EnumSource(value = OrderStatusEnum.class, names = {"PAID", "CANCELLED"})
    void shouldRejectPaidTransitionFromTerminalState(OrderStatusEnum status) {
        // Arrange
        Order order = new Order();
        order.getOrderInfo().setStatus(status);

        // Act
        BizException exception = assertThrows(BizException.class, () -> OrderDomainService.markPaid(order));

        // Assert
        assertEquals(PayServiceErrorCode.INVALID_STATUS.getCode(), exception.getCode());
        assertEquals(status, order.getOrderInfo().getStatus());
    }

    @ParameterizedTest
    @EnumSource(value = OrderStatusEnum.class, names = {"PAID", "CANCELLED"})
    void shouldRejectCancelFromTerminalState(OrderStatusEnum status) {
        // Arrange
        Order order = new Order();
        order.getOrderInfo().setStatus(status);

        // Act
        BizException exception = assertThrows(BizException.class, () -> OrderDomainService.cancel(order));

        // Assert
        assertEquals(PayServiceErrorCode.INVALID_STATUS.getCode(), exception.getCode());
        assertEquals(status, order.getOrderInfo().getStatus());
    }

    @Test
    void shouldRejectIncompleteOrder() {
        // Arrange
        Order order = new Order();

        // Act
        BizException exception = assertThrows(BizException.class, () -> OrderDomainService.markPaid(order));

        // Assert
        assertEquals(PayServiceErrorCode.INVALID_STATUS.getCode(), exception.getCode());
        assertEquals(null, order.getOrderInfo().getStatus());
    }
}
