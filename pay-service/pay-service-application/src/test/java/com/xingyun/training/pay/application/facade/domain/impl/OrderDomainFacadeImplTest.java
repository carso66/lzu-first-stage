package com.xingyun.training.pay.application.facade.domain.impl;

import com.xingyun.training.pay.common.enums.order.OrderStatus;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import com.xingyun.training.pay.domain.aggregate.order.repository.OrderRepository;
import com.xingyun.training.pay.domain.aggregate.order.root.Order;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * <p> @description 订单域门面实现单元测试（Mockito，不启动 Spring）。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
class OrderDomainFacadeImplTest {

    private final OrderRepository orderRepository = mock(OrderRepository.class);
    private final OrderDomainFacadeImpl orderDomainFacade = new OrderDomainFacadeImpl(orderRepository);

    private Order createdOrder;

    @BeforeEach
    void setUp() {
        createdOrder = new Order();
        createdOrder.setOrderNo("O001");
        createdOrder.setStatus(OrderStatus.CREATED);
    }

    @Test
    void createOrder_shouldSaveAndReturnOrder() {
        when(orderRepository.save(createdOrder)).thenReturn(createdOrder);
        Order result = orderDomainFacade.createOrder(createdOrder);
        assertSame(createdOrder, result);
        verify(orderRepository).save(createdOrder);
    }

    @Test
    void getOrder_shouldReturnOrderWhenFound() {
        when(orderRepository.findByOrderNo("O001")).thenReturn(Optional.of(createdOrder));
        assertSame(createdOrder, orderDomainFacade.getOrder("O001"));
    }

    @Test
    void getOrder_shouldThrowOrderNotFoundWhenAbsent() {
        when(orderRepository.findByOrderNo("O001")).thenReturn(Optional.empty());
        BizException ex = assertThrows(BizException.class, () -> orderDomainFacade.getOrder("O001"));
        assertEquals(PayServiceErrorCode.ORDER_NOT_FOUND.getCode(), ex.getCode());
    }

    @Test
    void markPaid_shouldUpdateCreatedToPaid() {
        when(orderRepository.findByOrderNo("O001")).thenReturn(Optional.of(createdOrder));
        when(orderRepository.updateStatus("O001", OrderStatus.CREATED, OrderStatus.PAID)).thenReturn(true);
        assertTrue(orderDomainFacade.markPaid("O001"));
        verify(orderRepository).updateStatus("O001", OrderStatus.CREATED, OrderStatus.PAID);
    }

    @Test
    void markPaid_shouldThrowInvalidStatusWhenAlreadyPaid() {
        Order paid = new Order();
        paid.setOrderNo("O001");
        paid.setStatus(OrderStatus.PAID);
        when(orderRepository.findByOrderNo("O001")).thenReturn(Optional.of(paid));
        BizException ex = assertThrows(BizException.class, () -> orderDomainFacade.markPaid("O001"));
        assertEquals(PayServiceErrorCode.INVALID_STATUS.getCode(), ex.getCode());
        verify(orderRepository, never()).updateStatus(anyString(), any(OrderStatus.class), any(OrderStatus.class));
    }

    @Test
    void markPaid_shouldThrowInvalidStatusWhenCancelled() {
        Order cancelled = new Order();
        cancelled.setOrderNo("O001");
        cancelled.setStatus(OrderStatus.CANCELLED);
        when(orderRepository.findByOrderNo("O001")).thenReturn(Optional.of(cancelled));
        BizException ex = assertThrows(BizException.class, () -> orderDomainFacade.markPaid("O001"));
        assertEquals(PayServiceErrorCode.INVALID_STATUS.getCode(), ex.getCode());
        verify(orderRepository, never()).updateStatus(anyString(), any(OrderStatus.class), any(OrderStatus.class));
    }

    @Test
    void markPaid_shouldThrowInvalidStatusWhenUpdateAffectsZeroRow() {
        when(orderRepository.findByOrderNo("O001")).thenReturn(Optional.of(createdOrder));
        when(orderRepository.updateStatus("O001", OrderStatus.CREATED, OrderStatus.PAID)).thenReturn(false);
        BizException ex = assertThrows(BizException.class, () -> orderDomainFacade.markPaid("O001"));
        assertEquals(PayServiceErrorCode.INVALID_STATUS.getCode(), ex.getCode());
    }

    @Test
    void cancel_shouldUpdateCreatedToCancelled() {
        when(orderRepository.findByOrderNo("O001")).thenReturn(Optional.of(createdOrder));
        when(orderRepository.updateStatus("O001", OrderStatus.CREATED, OrderStatus.CANCELLED)).thenReturn(true);
        assertTrue(orderDomainFacade.cancel("O001"));
        verify(orderRepository).updateStatus("O001", OrderStatus.CREATED, OrderStatus.CANCELLED);
    }

    @Test
    void cancel_shouldThrowInvalidStatusWhenAlreadyPaid() {
        Order paid = new Order();
        paid.setOrderNo("O001");
        paid.setStatus(OrderStatus.PAID);
        when(orderRepository.findByOrderNo("O001")).thenReturn(Optional.of(paid));
        BizException ex = assertThrows(BizException.class, () -> orderDomainFacade.cancel("O001"));
        assertEquals(PayServiceErrorCode.INVALID_STATUS.getCode(), ex.getCode());
        verify(orderRepository, never()).updateStatus(anyString(), any(OrderStatus.class), any(OrderStatus.class));
    }

    @Test
    void cancel_shouldThrowInvalidStatusWhenUpdateAffectsZeroRow() {
        when(orderRepository.findByOrderNo("O001")).thenReturn(Optional.of(createdOrder));
        when(orderRepository.updateStatus("O001", OrderStatus.CREATED, OrderStatus.CANCELLED)).thenReturn(false);
        BizException ex = assertThrows(BizException.class, () -> orderDomainFacade.cancel("O001"));
        assertEquals(PayServiceErrorCode.INVALID_STATUS.getCode(), ex.getCode());
    }
}
