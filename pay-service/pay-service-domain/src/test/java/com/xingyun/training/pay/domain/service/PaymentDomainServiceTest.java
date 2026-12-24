package com.xingyun.training.pay.domain.service;

import com.xingyun.training.pay.common.enums.order.OrderStatusEnum;
import com.xingyun.training.pay.common.enums.payment.PaymentStatusEnum;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import com.xingyun.training.pay.domain.aggregate.order.root.Order;
import com.xingyun.training.pay.domain.aggregate.payment.root.Payment;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * <p> @description 验证支付单计价、复用及终态保护。
 *
 * @author : 李松岩
 * @date : 2026-12-24
 **/
class PaymentDomainServiceTest {

    @Test
    void createsInitPaymentUsingOrderAmount() {
        // Arrange
        Order order = new Order();
        order.getOrderInfo().setOrderNo("ORD-TEST");
        order.getOrderInfo().setStatus(OrderStatusEnum.CREATED);
        order.getOrderInfo().setAmount(4500L);

        // Act
        Payment payment = PaymentDomainService.create("PAY-TEST", order);
        PaymentDomainService.assertReusable(payment);

        // Assert
        assertEquals("PAY-TEST", payment.getPaymentInfo().getPaymentNo());
        assertEquals("ORD-TEST", payment.getPaymentInfo().getOrderNo());
        assertEquals(4500L, payment.getPaymentInfo().getAmount());
        assertEquals(PaymentStatusEnum.INIT, payment.getPaymentInfo().getStatus());
    }

    @Test
    void transitionsInitPaymentsToTheirRequestedTerminalStates() {
        // Arrange
        Payment successful = payment(PaymentStatusEnum.INIT);
        Payment failed = payment(PaymentStatusEnum.INIT);

        // Act
        PaymentDomainService.markSuccess(successful);
        PaymentDomainService.markFailed(failed);

        // Assert
        assertEquals(PaymentStatusEnum.SUCCESS, successful.getPaymentInfo().getStatus());
        assertEquals(PaymentStatusEnum.FAILED, failed.getPaymentInfo().getStatus());
    }

    @ParameterizedTest
    @NullSource
    @EnumSource(value = PaymentStatusEnum.class, names = {"SUCCESS", "FAILED"})
    void rejectsReuseAndTransitionsFromNonInitStates(PaymentStatusEnum status) {
        // Arrange
        Payment payment = payment(status);

        // Act
        BizException reuse = assertThrows(BizException.class, () -> PaymentDomainService.assertReusable(payment));
        BizException success = assertThrows(BizException.class, () -> PaymentDomainService.markSuccess(payment));
        BizException failure = assertThrows(BizException.class, () -> PaymentDomainService.markFailed(payment));

        // Assert
        assertEquals(PayServiceErrorCode.INVALID_STATUS, reuse.getErrorCode());
        assertEquals(PayServiceErrorCode.INVALID_STATUS, success.getErrorCode());
        assertEquals(PayServiceErrorCode.INVALID_STATUS, failure.getErrorCode());
        assertEquals(status, payment.getPaymentInfo().getStatus());
    }

    @Test
    void rejectsCreatingPaymentWithoutValidOrderAmount() {
        // Arrange
        Order order = new Order();
        order.getOrderInfo().setOrderNo("ORD-TEST");
        order.getOrderInfo().setStatus(OrderStatusEnum.CREATED);
        order.getOrderInfo().setAmount(0L);

        // Act
        BizException error = assertThrows(BizException.class, () -> PaymentDomainService.create("PAY-TEST", order));

        // Assert
        assertEquals(PayServiceErrorCode.PARAM_ERROR, error.getErrorCode());
    }

    private Payment payment(PaymentStatusEnum status) {
        Payment payment = new Payment();
        payment.getPaymentInfo().setStatus(status);
        return payment;
    }
}
