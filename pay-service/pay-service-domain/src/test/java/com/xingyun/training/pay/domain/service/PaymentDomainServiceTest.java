package com.xingyun.training.pay.domain.service;

import com.xingyun.training.pay.common.api.ErrorCode;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.model.OrderStatus;
import com.xingyun.training.pay.common.model.PaymentStatus;
import com.xingyun.training.pay.domain.model.order.Order;
import com.xingyun.training.pay.domain.model.payment.Payment;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * 支付领域规则的纯 JUnit 测试：不启动 Spring、不连接数据库。
 * 用例编号对应第 4 步设计文档 PDS-01～PDS-04。
 */
class PaymentDomainServiceTest {

    @Test
    void createsInitPaymentFromCreatedOrder() {
        Order order = order(OrderStatus.CREATED, 4500L);

        Payment payment = PaymentDomainService.createPayment("PAY-100", order);

        assertEquals("PAY-100", payment.getPaymentNo());
        assertEquals("ORD-1", payment.getOrderNo());
        assertEquals(4500L, payment.getAmount());
        assertEquals(PaymentStatus.INIT, payment.getStatus());
        assertEquals("ORD-1", payment.getIdempotentKey());
        assertNull(payment.getId());
    }

    @Test
    void keepsZeroAmountForZeroAmountOrder() {
        Payment payment = PaymentDomainService.createPayment("PAY-101",
                order(OrderStatus.CREATED, 0L));

        assertEquals(0L, payment.getAmount());
        assertEquals(PaymentStatus.INIT, payment.getStatus());
    }

    @ParameterizedTest
    @EnumSource(value = OrderStatus.class, names = {"PAID", "CANCELLED"})
    void refusesToCreatePaymentForNonCreatedOrder(OrderStatus status) {
        Order order = order(status, 4500L);

        assertCode(ErrorCode.INVALID_STATUS, () -> PaymentDomainService.createPayment("PAY-102", order));
        assertEquals(status, order.getStatus());
    }

    @Test
    void allowsInitiatingForCreatedOrderWithNoPaymentOrInitPayment() {
        Order order = order(OrderStatus.CREATED, 4500L);

        assertDoesNotThrow(() -> PaymentDomainService.assertCanInitiate(order, null));
        Payment init = payment(PaymentStatus.INIT);
        assertDoesNotThrow(() -> PaymentDomainService.assertCanInitiate(order, init));
    }

    @Test
    void rejectsInitiatingWhenCreatedOrderAlreadyHasFinalPayment() {
        Order order = order(OrderStatus.CREATED, 4500L);

        assertEquals(PaymentStatus.SUCCESS, payment(PaymentStatus.SUCCESS).getStatus());
        assertCode(ErrorCode.DUPLICATE_PAY,
                () -> PaymentDomainService.assertCanInitiate(order, payment(PaymentStatus.SUCCESS)));
        assertCode(ErrorCode.DUPLICATE_PAY,
                () -> PaymentDomainService.assertCanInitiate(order, payment(PaymentStatus.FAILED)));
    }

    @ParameterizedTest
    @EnumSource(value = OrderStatus.class, names = {"PAID", "CANCELLED"})
    void rejectsInitiatingForNonCreatedOrderRegardlessOfExistingPayment(OrderStatus orderStatus) {
        List<Payment> existingPayments = Arrays.<Payment>asList(
                null, payment(PaymentStatus.INIT), payment(PaymentStatus.SUCCESS), payment(PaymentStatus.FAILED));

        for (Payment existing : existingPayments) {
            // 固定先判订单：即使 existing 为 SUCCESS/FAILED，也必须报 5104 而不是 5103。
            assertCode(ErrorCode.INVALID_STATUS,
                    () -> PaymentDomainService.assertCanInitiate(order(orderStatus, 4500L), existing));
        }
    }

    @ParameterizedTest
    @EnumSource(PaymentStatus.class)
    void mockSuccessGuardAllowsOnlyInitAndSuccess(PaymentStatus status) {
        Payment payment = payment(status);

        if (status == PaymentStatus.FAILED) {
            assertCode(ErrorCode.INVALID_STATUS, () -> PaymentDomainService.assertCanMockSuccess(payment));
        } else {
            // SUCCESS 仅表示幂等短路可通过守卫；实际更新仍由 INIT 条件更新约束。
            assertDoesNotThrow(() -> PaymentDomainService.assertCanMockSuccess(payment));
        }
        assertEquals(status, payment.getStatus());
    }

    @ParameterizedTest
    @EnumSource(PaymentStatus.class)
    void markFailedGuardAllowsOnlyInit(PaymentStatus status) {
        Payment payment = payment(status);

        if (status == PaymentStatus.INIT) {
            assertDoesNotThrow(() -> PaymentDomainService.assertCanMarkFailed(payment));
        } else {
            assertCode(ErrorCode.INVALID_STATUS, () -> PaymentDomainService.assertCanMarkFailed(payment));
        }
        assertEquals(status, payment.getStatus());
    }

    @Test
    void rejectsMissingPaymentInGuards() {
        assertCode(ErrorCode.INVALID_STATUS, () -> PaymentDomainService.assertCanMockSuccess(null));
        assertCode(ErrorCode.INVALID_STATUS, () -> PaymentDomainService.assertCanMarkFailed(null));
    }

    private static void assertCode(ErrorCode expected, Executable executable) {
        BizException exception = assertThrows(BizException.class, executable);
        assertEquals(expected.getCode(), exception.getCode());
    }

    private static Order order(OrderStatus status, long amount) {
        Order order = new Order();
        order.setOrderNo("ORD-1");
        order.setBuyerId(7L);
        order.setStatus(status);
        order.setAmount(amount);
        return order;
    }

    private static Payment payment(PaymentStatus status) {
        Payment payment = new Payment();
        payment.setPaymentNo("PAY-1");
        payment.setOrderNo("ORD-1");
        payment.setStatus(status);
        return payment;
    }
}
