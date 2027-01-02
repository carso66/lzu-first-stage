package com.xingyun.training.pay.domain.service;

import com.xingyun.training.pay.common.enums.order.OrderStatus;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import com.xingyun.training.pay.domain.aggregate.order.entity.OrderItem;
import com.xingyun.training.pay.domain.aggregate.order.root.Order;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * <p> @description 订单领域服务单元测试（纯 JUnit 5，零容器）。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
class OrderDomainServiceTest {

    @Test
    void calcItemAmount_shouldMultiplyPriceByQuantity() {
        assertEquals(1000L, OrderDomainService.calcItemAmount(200L, 5));
    }

    @Test
    void calcOrderAmount_shouldSumItemAmounts() {
        OrderItem item1 = new OrderItem();
        item1.setAmount(100L);
        OrderItem item2 = new OrderItem();
        item2.setAmount(250L);

        assertEquals(350L, OrderDomainService.calcOrderAmount(Arrays.asList(item1, item2)));
    }

    @Test
    void calcOrderAmount_shouldReturnZeroWhenEmpty() {
        assertEquals(0L, OrderDomainService.calcOrderAmount(Collections.emptyList()));
    }

    @Test
    void assertCanPay_shouldPassWhenCreated() {
        Order order = new Order();
        order.setStatus(OrderStatus.CREATED);
        OrderDomainService.assertCanPay(order);
    }

    @Test
    void assertCanPay_shouldThrowWhenPaid() {
        Order order = new Order();
        order.setStatus(OrderStatus.PAID);
        BizException ex = assertThrows(BizException.class, () -> OrderDomainService.assertCanPay(order));
        assertEquals(PayServiceErrorCode.INVALID_STATUS.getCode(), ex.getCode());
    }

    @Test
    void assertCanPay_shouldThrowWhenCancelled() {
        Order order = new Order();
        order.setStatus(OrderStatus.CANCELLED);
        BizException ex = assertThrows(BizException.class, () -> OrderDomainService.assertCanPay(order));
        assertEquals(PayServiceErrorCode.INVALID_STATUS.getCode(), ex.getCode());
    }

    @Test
    void assertCanCancel_shouldPassWhenCreated() {
        Order order = new Order();
        order.setStatus(OrderStatus.CREATED);
        OrderDomainService.assertCanCancel(order);
    }

    @Test
    void assertCanCancel_shouldThrowWhenPaid() {
        Order order = new Order();
        order.setStatus(OrderStatus.PAID);
        BizException ex = assertThrows(BizException.class, () -> OrderDomainService.assertCanCancel(order));
        assertEquals(PayServiceErrorCode.INVALID_STATUS.getCode(), ex.getCode());
    }

    @Test
    void assertCanCancel_shouldThrowWhenCancelled() {
        Order order = new Order();
        order.setStatus(OrderStatus.CANCELLED);
        BizException ex = assertThrows(BizException.class, () -> OrderDomainService.assertCanCancel(order));
        assertEquals(PayServiceErrorCode.INVALID_STATUS.getCode(), ex.getCode());
    }
}
