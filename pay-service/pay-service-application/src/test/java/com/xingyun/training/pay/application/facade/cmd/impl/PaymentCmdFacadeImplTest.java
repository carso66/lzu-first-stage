package com.xingyun.training.pay.application.facade.cmd.impl;

import com.xingyun.training.pay.application.facade.domain.OrderDomainFacade;
import com.xingyun.training.pay.application.facade.domain.PaymentDomainFacade;
import com.xingyun.training.pay.client.request.CreatePaymentRequest;
import com.xingyun.training.pay.client.response.PaymentResponse;
import com.xingyun.training.pay.common.enums.order.OrderStatus;
import com.xingyun.training.pay.common.enums.payment.PaymentStatus;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import com.xingyun.training.pay.domain.aggregate.order.root.Order;
import com.xingyun.training.pay.domain.aggregate.payment.root.Payment;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * <p> @description 支付单命令门面编排单元测试（Mockito，不启动 Spring）。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
class PaymentCmdFacadeImplTest {

    private final OrderDomainFacade orderDomainFacade = mock(OrderDomainFacade.class);
    private final PaymentDomainFacade paymentDomainFacade = mock(PaymentDomainFacade.class);
    private final PaymentCmdFacadeImpl facade = new PaymentCmdFacadeImpl(orderDomainFacade, paymentDomainFacade);

    @Test
    void create_shouldCreatePaymentForCreatedOrder() {
        Order order = new Order();
        order.setOrderNo("O001");
        order.setStatus(OrderStatus.CREATED);
        order.setAmount(1000L);
        when(orderDomainFacade.getOrder("O001")).thenReturn(order);
        Payment payment = new Payment();
        payment.setPaymentNo("P001");
        payment.setOrderNo("O001");
        payment.setAmount(1000L);
        payment.setStatus(PaymentStatus.INIT);
        when(paymentDomainFacade.createPayment("O001", 1000L)).thenReturn(payment);

        PaymentResponse response = facade.create(createPaymentRequest("O001"));

        assertEquals("P001", response.getPaymentNo());
        assertEquals(PaymentStatus.INIT.name(), response.getStatus());
        verify(paymentDomainFacade).createPayment("O001", 1000L);
    }

    @Test
    void create_shouldThrowInvalidStatusWhenOrderNotCreated() {
        Order order = new Order();
        order.setOrderNo("O001");
        order.setStatus(OrderStatus.PAID);
        when(orderDomainFacade.getOrder("O001")).thenReturn(order);

        BizException ex = assertThrows(BizException.class, () -> facade.create(createPaymentRequest("O001")));

        assertEquals(PayServiceErrorCode.INVALID_STATUS.getCode(), ex.getCode());
        verify(paymentDomainFacade, never()).createPayment(anyString(), any());
    }

    @Test
    void mockSuccess_shouldMarkSuccessAndMarkPaid() {
        Payment init = payment("P001", "O001", PaymentStatus.INIT);
        Payment success = payment("P001", "O001", PaymentStatus.SUCCESS);
        when(paymentDomainFacade.getPayment("P001")).thenReturn(init, success);
        when(paymentDomainFacade.markSuccess("P001")).thenReturn(true);

        PaymentResponse response = facade.mockSuccess("P001");

        assertEquals(PaymentStatus.SUCCESS.name(), response.getStatus());
        verify(paymentDomainFacade).markSuccess("P001");
        verify(orderDomainFacade).markPaid("O001");
    }

    @Test
    void mockSuccess_shouldBeIdempotentWhenAlreadySuccess() {
        Payment success = payment("P001", "O001", PaymentStatus.SUCCESS);
        when(paymentDomainFacade.getPayment("P001")).thenReturn(success);

        PaymentResponse response = facade.mockSuccess("P001");

        assertEquals(PaymentStatus.SUCCESS.name(), response.getStatus());
        verify(paymentDomainFacade, never()).markSuccess(anyString());
        verify(orderDomainFacade, never()).markPaid(anyString());
    }

    @Test
    void mockSuccess_shouldThrowInvalidStatusWhenPaymentFailed() {
        Payment failed = payment("P001", "O001", PaymentStatus.FAILED);
        when(paymentDomainFacade.getPayment("P001")).thenReturn(failed);
        when(paymentDomainFacade.markSuccess("P001")).thenThrow(new BizException(PayServiceErrorCode.INVALID_STATUS));

        BizException ex = assertThrows(BizException.class, () -> facade.mockSuccess("P001"));

        assertEquals(PayServiceErrorCode.INVALID_STATUS.getCode(), ex.getCode());
        verify(orderDomainFacade, never()).markPaid(anyString());
    }

    private static CreatePaymentRequest createPaymentRequest(String orderNo) {
        CreatePaymentRequest request = new CreatePaymentRequest();
        request.setOrderNo(orderNo);
        return request;
    }

    private static Payment payment(String paymentNo, String orderNo, PaymentStatus status) {
        Payment payment = new Payment();
        payment.setPaymentNo(paymentNo);
        payment.setOrderNo(orderNo);
        payment.setAmount(1000L);
        payment.setStatus(status);
        return payment;
    }
}
