package com.xingyun.training.pay.application.facade.query.impl;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.spi.ILoggingEvent;
import com.xingyun.training.pay.application.ability.UserAbilityProvider;
import com.xingyun.training.pay.application.facade.domain.OrderDomainFacade;
import com.xingyun.training.pay.application.facade.domain.PaymentDomainFacade;
import com.xingyun.training.pay.application.facade.support.LogCapture;
import com.xingyun.training.pay.client.response.PaymentResponse;
import com.xingyun.training.pay.common.api.ErrorCode;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.model.OrderStatus;
import com.xingyun.training.pay.common.model.PaymentStatus;
import com.xingyun.training.pay.domain.ability.user.UserAbility;
import com.xingyun.training.pay.domain.model.order.Order;
import com.xingyun.training.pay.domain.model.payment.Payment;
import com.xingyun.training.pay.domain.valueobject.BuyerInfo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 支付读用例编排单测：验证支付单/所属订单的存在性判定、归属过滤和损坏数据告警。
 */
class PaymentQueryFacadeImplTest {

    private static final String ORDER_NO = "ORD-1";
    private static final String PAYMENT_NO = "PAY-1";

    private UserAbilityProvider userAbilityProvider;
    private UserAbility userAbility;
    private PaymentDomainFacade paymentDomainFacade;
    private OrderDomainFacade orderDomainFacade;
    private PaymentQueryFacadeImpl facade;

    @BeforeEach
    void setUp() {
        userAbilityProvider = mock(UserAbilityProvider.class);
        userAbility = mock(UserAbility.class);
        paymentDomainFacade = mock(PaymentDomainFacade.class);
        orderDomainFacade = mock(OrderDomainFacade.class);
        facade = new PaymentQueryFacadeImpl(userAbilityProvider, paymentDomainFacade, orderDomainFacade);
    }

    @Test
    void detailMapsPaymentFieldsAfterCheckingOrderOwnership() {
        stubCurrentBuyer(7L);
        when(paymentDomainFacade.getByPaymentNo(PAYMENT_NO))
                .thenReturn(payment(PAYMENT_NO, ORDER_NO, PaymentStatus.SUCCESS, 1900L));
        when(orderDomainFacade.getByOrderNo(ORDER_NO))
                .thenReturn(order(ORDER_NO, 7L, OrderStatus.PAID));

        PaymentResponse response = facade.detail(PAYMENT_NO);

        assertEquals(PAYMENT_NO, response.getPaymentNo());
        assertEquals(ORDER_NO, response.getOrderNo());
        assertEquals(1900L, response.getAmount());
        assertEquals("SUCCESS", response.getStatus());
        verify(paymentDomainFacade).getByPaymentNo(PAYMENT_NO);
        verify(orderDomainFacade).getByOrderNo(ORDER_NO);
    }

    @Test
    void detailRejectsNonOwner() {
        stubCurrentBuyer(7L);
        when(paymentDomainFacade.getByPaymentNo(PAYMENT_NO))
                .thenReturn(payment(PAYMENT_NO, ORDER_NO, PaymentStatus.INIT, 1900L));
        when(orderDomainFacade.getByOrderNo(ORDER_NO))
                .thenReturn(order(ORDER_NO, 8L, OrderStatus.CREATED));

        BizException exception = assertThrows(BizException.class, () -> facade.detail(PAYMENT_NO));

        assertEquals(ErrorCode.FORBIDDEN.getCode(), exception.getCode());
    }

    @Test
    void detailWhenOrderMissingLogsErrorAndReturns500NotOrderNotFound() {
        stubCurrentBuyer(7L);
        when(paymentDomainFacade.getByPaymentNo(PAYMENT_NO))
                .thenReturn(payment(PAYMENT_NO, ORDER_NO, PaymentStatus.INIT, 1900L));
        when(orderDomainFacade.getByOrderNo(ORDER_NO))
                .thenThrow(new BizException(ErrorCode.ORDER_NOT_FOUND));

        try (LogCapture logs = new LogCapture(PaymentQueryFacadeImpl.class)) {
            BizException exception = assertThrows(BizException.class,
                    () -> facade.detail(PAYMENT_NO));

            assertEquals(ErrorCode.INTERNAL_ERROR.getCode(), exception.getCode());
            assertEquals(1, logs.events().size());
            ILoggingEvent event = logs.events().get(0);
            assertEquals(Level.ERROR, event.getLevel());
            String message = event.getFormattedMessage();
            assertTrue(message.contains("paymentNo=" + PAYMENT_NO));
            assertTrue(message.contains("orderNo=" + ORDER_NO));
            // 不泄露支付状态等业务信息。
            assertTrue(!message.contains("INIT") && !message.contains("SUCCESS"));
        }
    }

    @Test
    void detailPropagatesOtherOrderLookupErrorsWithoutMappingTo500() {
        stubCurrentBuyer(7L);
        when(paymentDomainFacade.getByPaymentNo(PAYMENT_NO))
                .thenReturn(payment(PAYMENT_NO, ORDER_NO, PaymentStatus.INIT, 1900L));
        when(orderDomainFacade.getByOrderNo(ORDER_NO))
                .thenThrow(new BizException(ErrorCode.CONFLICT, "订单读取冲突"));

        BizException exception = assertThrows(BizException.class, () -> facade.detail(PAYMENT_NO));

        assertEquals(ErrorCode.CONFLICT.getCode(), exception.getCode());
        assertEquals("订单读取冲突", exception.getMessage());
    }

    @Test
    void detailPropagatesMissingPayment5101WithoutLookingUpOrder() {
        stubCurrentBuyer(7L);
        when(paymentDomainFacade.getByPaymentNo(PAYMENT_NO))
                .thenThrow(new BizException(ErrorCode.PAYMENT_NOT_FOUND));

        BizException exception = assertThrows(BizException.class, () -> facade.detail(PAYMENT_NO));

        assertEquals(ErrorCode.PAYMENT_NOT_FOUND.getCode(), exception.getCode());
        verifyNoInteractions(orderDomainFacade);
    }

    @Test
    void detailResolvesCurrentBuyerBeforeReadingPayment() {
        when(userAbilityProvider.getDefault()).thenReturn(userAbility);
        when(userAbility.currentBuyer())
                .thenThrow(new BizException(ErrorCode.DEPENDENCY_UNAVAILABLE));

        BizException exception = assertThrows(BizException.class, () -> facade.detail(PAYMENT_NO));

        assertEquals(ErrorCode.DEPENDENCY_UNAVAILABLE.getCode(), exception.getCode());
        verifyNoInteractions(paymentDomainFacade, orderDomainFacade);
    }

    private void stubCurrentBuyer(long buyerId) {
        when(userAbilityProvider.getDefault()).thenReturn(userAbility);
        BuyerInfo buyer = new BuyerInfo();
        buyer.setBuyerId(buyerId);
        buyer.setStatus(1);
        when(userAbility.currentBuyer()).thenReturn(buyer);
    }

    private static Order order(String orderNo, long buyerId, OrderStatus status) {
        Order order = new Order();
        order.setOrderNo(orderNo);
        order.setBuyerId(buyerId);
        order.setStatus(status);
        return order;
    }

    private static Payment payment(String paymentNo, String orderNo, PaymentStatus status, long amount) {
        Payment payment = new Payment();
        payment.setPaymentNo(paymentNo);
        payment.setOrderNo(orderNo);
        payment.setStatus(status);
        payment.setAmount(amount);
        payment.setIdempotentKey(orderNo);
        return payment;
    }
}
