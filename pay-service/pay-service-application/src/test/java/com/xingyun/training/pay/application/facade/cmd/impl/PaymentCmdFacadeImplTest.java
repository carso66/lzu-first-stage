package com.xingyun.training.pay.application.facade.cmd.impl;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.spi.ILoggingEvent;
import com.xingyun.training.pay.application.ability.UserAbilityProvider;
import com.xingyun.training.pay.application.facade.domain.OrderDomainFacade;
import com.xingyun.training.pay.application.facade.domain.PaymentDomainFacade;
import com.xingyun.training.pay.application.facade.support.LogCapture;
import com.xingyun.training.pay.client.request.CreatePaymentRequest;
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
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.transaction.annotation.Transactional;

import java.lang.reflect.Method;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

/**
 * 支付写用例编排单测：覆盖创建支付单的复用/并发冲突分支，以及 mock-success 的顺序、
 * 幂等、归属与失败前不写库。真正的事务回滚由 server 模块集成测试验证。
 */
class PaymentCmdFacadeImplTest {

    private static final String ORDER_NO = "ORD-1";
    private static final String PAYMENT_NO = "PAY-1";

    private UserAbilityProvider userAbilityProvider;
    private UserAbility userAbility;
    private PaymentDomainFacade paymentDomainFacade;
    private OrderDomainFacade orderDomainFacade;
    private PaymentCmdFacadeImpl facade;

    @BeforeEach
    void setUp() {
        userAbilityProvider = mock(UserAbilityProvider.class);
        userAbility = mock(UserAbility.class);
        paymentDomainFacade = mock(PaymentDomainFacade.class);
        orderDomainFacade = mock(OrderDomainFacade.class);
        facade = new PaymentCmdFacadeImpl(userAbilityProvider, paymentDomainFacade, orderDomainFacade);
    }

    @Test
    void createReusesExistingInitPaymentWithoutSavingAgain() {
        stubCurrentBuyer(7L);
        when(orderDomainFacade.getByOrderNo(ORDER_NO))
                .thenReturn(order(ORDER_NO, 7L, OrderStatus.CREATED, 1900L));
        Payment init = payment(PAYMENT_NO, ORDER_NO, PaymentStatus.INIT, 1900L);
        when(paymentDomainFacade.findByOrderNo(ORDER_NO)).thenReturn(Optional.of(init));

        PaymentResponse response = facade.create(paymentRequest(ORDER_NO));

        assertEquals(PAYMENT_NO, response.getPaymentNo());
        assertEquals(ORDER_NO, response.getOrderNo());
        assertEquals(1900L, response.getAmount());
        assertEquals("INIT", response.getStatus());
        verify(paymentDomainFacade, never()).save(any(Payment.class));
        verify(paymentDomainFacade).findByOrderNo(ORDER_NO);
    }

    @Test
    void createWhenNoExistingPaymentGeneratesAndSavesInitPayment() {
        stubCurrentBuyer(7L);
        when(orderDomainFacade.getByOrderNo(ORDER_NO))
                .thenReturn(order(ORDER_NO, 7L, OrderStatus.CREATED, 1900L));
        when(paymentDomainFacade.findByOrderNo(ORDER_NO)).thenReturn(Optional.empty());
        when(paymentDomainFacade.save(any(Payment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PaymentResponse response = facade.create(paymentRequest(ORDER_NO));

        ArgumentCaptor<Payment> captor = ArgumentCaptor.forClass(Payment.class);
        verify(paymentDomainFacade).save(captor.capture());
        Payment saved = captor.getValue();
        assertTrue(saved.getPaymentNo().matches("PAY[0-9a-f]{32}"));
        assertEquals(saved.getPaymentNo(), response.getPaymentNo());
        assertEquals(ORDER_NO, saved.getOrderNo());
        assertEquals(ORDER_NO, saved.getIdempotentKey());
        assertEquals(1900L, saved.getAmount());
        assertEquals(PaymentStatus.INIT, saved.getStatus());
        assertEquals(ORDER_NO, response.getOrderNo());
        assertEquals(1900L, response.getAmount());
        assertEquals("INIT", response.getStatus());
    }

    @Test
    void createRejectsNonOwnerBeforeOrderStatusOrPaymentLookup() {
        stubCurrentBuyer(7L);
        // 订单已是 PAID，若先看状态会变成 5104；必须由归属校验先返回 403。
        when(orderDomainFacade.getByOrderNo(ORDER_NO))
                .thenReturn(order(ORDER_NO, 8L, OrderStatus.PAID, 1900L));

        BizException exception = assertThrows(BizException.class,
                () -> facade.create(paymentRequest(ORDER_NO)));

        assertEquals(ErrorCode.FORBIDDEN.getCode(), exception.getCode());
        verifyNoInteractions(paymentDomainFacade);
    }

    @Test
    void createRejectsNonCreatedOrderBeforePaymentLookup() {
        stubCurrentBuyer(7L);
        when(orderDomainFacade.getByOrderNo(ORDER_NO))
                .thenReturn(order(ORDER_NO, 7L, OrderStatus.PAID, 1900L));

        BizException exception = assertThrows(BizException.class,
                () -> facade.create(paymentRequest(ORDER_NO)));

        assertEquals(ErrorCode.INVALID_STATUS.getCode(), exception.getCode());
        verifyNoInteractions(paymentDomainFacade);
    }

    @Test
    void createRejectsExistingNonInitPaymentAsDuplicatePay() {
        stubCurrentBuyer(7L);
        when(orderDomainFacade.getByOrderNo(ORDER_NO))
                .thenReturn(order(ORDER_NO, 7L, OrderStatus.CREATED, 1900L));
        when(paymentDomainFacade.findByOrderNo(ORDER_NO))
                .thenReturn(Optional.of(payment(PAYMENT_NO, ORDER_NO, PaymentStatus.FAILED, 1900L)));

        BizException exception = assertThrows(BizException.class,
                () -> facade.create(paymentRequest(ORDER_NO)));

        assertEquals(ErrorCode.DUPLICATE_PAY.getCode(), exception.getCode());
        verify(paymentDomainFacade, never()).save(any(Payment.class));
    }

    @Test
    void createReusesInitPaymentFoundAfterDuplicateKeyConflict() {
        stubCurrentBuyer(7L);
        when(orderDomainFacade.getByOrderNo(ORDER_NO))
                .thenReturn(order(ORDER_NO, 7L, OrderStatus.CREATED, 1900L));
        Payment init = payment("PAY-other", ORDER_NO, PaymentStatus.INIT, 1900L);
        when(paymentDomainFacade.findByOrderNo(ORDER_NO))
                .thenReturn(Optional.empty(), Optional.of(init));
        when(paymentDomainFacade.save(any(Payment.class)))
                .thenThrow(new DuplicateKeyException("uk_payment_order"));

        PaymentResponse response = facade.create(paymentRequest(ORDER_NO));

        assertEquals("PAY-other", response.getPaymentNo());
        assertEquals("INIT", response.getStatus());
        verify(paymentDomainFacade, times(2)).findByOrderNo(ORDER_NO);
        verify(orderDomainFacade, times(1)).getByOrderNo(ORDER_NO);
        verify(paymentDomainFacade, times(1)).save(any(Payment.class));
    }

    @Test
    void createAfterConflictReturns5103WhenLatestOrderCreatedAndPaymentNonInit() {
        stubCurrentBuyer(7L);
        when(orderDomainFacade.getByOrderNo(ORDER_NO))
                .thenReturn(order(ORDER_NO, 7L, OrderStatus.CREATED, 1900L),
                        order(ORDER_NO, 7L, OrderStatus.CREATED, 1900L));
        when(paymentDomainFacade.findByOrderNo(ORDER_NO))
                .thenReturn(Optional.empty(),
                        Optional.of(payment("PAY-other", ORDER_NO, PaymentStatus.SUCCESS, 1900L)));
        when(paymentDomainFacade.save(any(Payment.class)))
                .thenThrow(new DuplicateKeyException("uk_payment_order"));

        BizException exception = assertThrows(BizException.class,
                () -> facade.create(paymentRequest(ORDER_NO)));

        // D06 方案 1：最新订单仍是 CREATED，已有 SUCCESS 支付单 -> 重复支付 5103。
        assertEquals(ErrorCode.DUPLICATE_PAY.getCode(), exception.getCode());
        verify(orderDomainFacade, times(2)).getByOrderNo(ORDER_NO);
        verify(paymentDomainFacade, times(2)).findByOrderNo(ORDER_NO);
    }

    @Test
    void createAfterConflictReturns5104WhenLatestOrderIsNoLongerCreated() {
        stubCurrentBuyer(7L);
        when(orderDomainFacade.getByOrderNo(ORDER_NO))
                .thenReturn(order(ORDER_NO, 7L, OrderStatus.CREATED, 1900L),
                        order(ORDER_NO, 7L, OrderStatus.PAID, 1900L));
        when(paymentDomainFacade.findByOrderNo(ORDER_NO))
                .thenReturn(Optional.empty(),
                        Optional.of(payment("PAY-other", ORDER_NO, PaymentStatus.SUCCESS, 1900L)));
        when(paymentDomainFacade.save(any(Payment.class)))
                .thenThrow(new DuplicateKeyException("uk_payment_order"));

        BizException exception = assertThrows(BizException.class,
                () -> facade.create(paymentRequest(ORDER_NO)));

        // 重查时必须用最新订单状态：订单已 PAID，优先于已有的非 INIT 支付单返回 5104。
        assertEquals(ErrorCode.INVALID_STATUS.getCode(), exception.getCode());
        verify(orderDomainFacade, times(2)).getByOrderNo(ORDER_NO);
    }

    @Test
    void createLogsErrorAndReturns409WhenConflictReReadStillFindsNoPayment() {
        stubCurrentBuyer(7L);
        when(orderDomainFacade.getByOrderNo(ORDER_NO))
                .thenReturn(order(ORDER_NO, 7L, OrderStatus.CREATED, 1900L));
        when(paymentDomainFacade.findByOrderNo(ORDER_NO))
                .thenReturn(Optional.empty(), Optional.empty());
        when(paymentDomainFacade.save(any(Payment.class)))
                .thenThrow(new DuplicateKeyException("uk_payment_order"));

        try (LogCapture logs = new LogCapture(PaymentCmdFacadeImpl.class)) {
            BizException exception = assertThrows(BizException.class,
                    () -> facade.create(paymentRequest(ORDER_NO)));

            assertEquals(ErrorCode.CONFLICT.getCode(), exception.getCode());
            assertEquals(1, logs.events().size());
            ILoggingEvent event = logs.events().get(0);
            assertEquals(Level.ERROR, event.getLevel());
            String message = event.getFormattedMessage();
            assertTrue(message.contains("orderNo=" + ORDER_NO));
            assertTrue(message.contains("DuplicateKeyException: uk_payment_order"));
            assertNotNull(event.getThrowableProxy());
            assertEquals(DuplicateKeyException.class.getName(), event.getThrowableProxy().getClassName());
        }

        verify(paymentDomainFacade, times(2)).findByOrderNo(ORDER_NO);
    }

    @Test
    void createRejectsBlankOrderNoBeforeUserOrDomainCall() {
        assertParamError(() -> facade.create(null));
        assertParamError(() -> facade.create(paymentRequest(null)));
        assertParamError(() -> facade.create(paymentRequest("   ")));

        verifyNoInteractions(userAbilityProvider, userAbility, paymentDomainFacade, orderDomainFacade);
    }

    @Test
    void mockSuccessUpdatesBothTablesInOrderAndReturnsSuccess() {
        stubMockSuccessReads(order(ORDER_NO, 7L, OrderStatus.CREATED, 1900L),
                payment(PAYMENT_NO, ORDER_NO, PaymentStatus.INIT, 1900L));
        when(paymentDomainFacade.markSuccessIfInit(PAYMENT_NO)).thenReturn(true);
        when(orderDomainFacade.markPaidIfCreated(ORDER_NO)).thenReturn(true);

        PaymentResponse response = facade.mockSuccess(PAYMENT_NO);

        InOrder inOrder = inOrder(paymentDomainFacade, orderDomainFacade);
        inOrder.verify(paymentDomainFacade).getByPaymentNoForUpdate(PAYMENT_NO);
        inOrder.verify(orderDomainFacade).findByOrderNo(ORDER_NO);
        inOrder.verify(paymentDomainFacade).markSuccessIfInit(PAYMENT_NO);
        inOrder.verify(orderDomainFacade).markPaidIfCreated(ORDER_NO);
        assertEquals(PAYMENT_NO, response.getPaymentNo());
        assertEquals(ORDER_NO, response.getOrderNo());
        assertEquals(1900L, response.getAmount());
        assertEquals("SUCCESS", response.getStatus());
        verifyNoMoreInteractions(paymentDomainFacade, orderDomainFacade);
    }

    @Test
    void mockSuccessIsIdempotentWhenPaymentAlreadySuccessAndOrderAlreadyPaid() {
        stubMockSuccessReads(order(ORDER_NO, 7L, OrderStatus.PAID, 1900L),
                payment(PAYMENT_NO, ORDER_NO, PaymentStatus.SUCCESS, 1900L));

        PaymentResponse response = facade.mockSuccess(PAYMENT_NO);

        assertEquals("SUCCESS", response.getStatus());
        verify(paymentDomainFacade, never()).markSuccessIfInit(anyString());
        verify(orderDomainFacade, never()).markPaidIfCreated(anyString());
    }

    @Test
    void mockSuccessRejectsNonOwnerEvenWhenPaymentAlreadySuccess() {
        stubMockSuccessReads(order(ORDER_NO, 8L, OrderStatus.PAID, 1900L),
                payment(PAYMENT_NO, ORDER_NO, PaymentStatus.SUCCESS, 1900L));

        BizException exception = assertThrows(BizException.class,
                () -> facade.mockSuccess(PAYMENT_NO));

        // 归属校验先于 SUCCESS 幂等返回，非本人不能拿到成功响应。
        assertEquals(ErrorCode.FORBIDDEN.getCode(), exception.getCode());
        verify(paymentDomainFacade, never()).markSuccessIfInit(anyString());
        verify(orderDomainFacade, never()).markPaidIfCreated(anyString());
    }

    @Test
    void mockSuccessRejectsFailedPaymentWithoutUpdate() {
        stubMockSuccessReads(order(ORDER_NO, 7L, OrderStatus.CREATED, 1900L),
                payment(PAYMENT_NO, ORDER_NO, PaymentStatus.FAILED, 1900L));

        BizException exception = assertThrows(BizException.class,
                () -> facade.mockSuccess(PAYMENT_NO));

        assertEquals(ErrorCode.INVALID_STATUS.getCode(), exception.getCode());
        verify(paymentDomainFacade, never()).markSuccessIfInit(anyString());
        verify(orderDomainFacade, never()).markPaidIfCreated(anyString());
    }

    @Test
    void mockSuccessRejectsNonCreatedOrderWithoutUpdate() {
        stubMockSuccessReads(order(ORDER_NO, 7L, OrderStatus.PAID, 1900L),
                payment(PAYMENT_NO, ORDER_NO, PaymentStatus.INIT, 1900L));

        BizException exception = assertThrows(BizException.class,
                () -> facade.mockSuccess(PAYMENT_NO));

        assertEquals(ErrorCode.INVALID_STATUS.getCode(), exception.getCode());
        verify(paymentDomainFacade, never()).markSuccessIfInit(anyString());
        verify(orderDomainFacade, never()).markPaidIfCreated(anyString());
    }

    @Test
    void mockSuccessStopsWhenPaymentConditionalUpdateMissesAndDoesNotUpdateOrder() {
        stubMockSuccessReads(order(ORDER_NO, 7L, OrderStatus.CREATED, 1900L),
                payment(PAYMENT_NO, ORDER_NO, PaymentStatus.INIT, 1900L));
        when(paymentDomainFacade.markSuccessIfInit(PAYMENT_NO)).thenReturn(false);

        BizException exception = assertThrows(BizException.class,
                () -> facade.mockSuccess(PAYMENT_NO));

        assertEquals(ErrorCode.INVALID_STATUS.getCode(), exception.getCode());
        verify(paymentDomainFacade).markSuccessIfInit(PAYMENT_NO);
        verify(orderDomainFacade, never()).markPaidIfCreated(anyString());
    }

    @Test
    void mockSuccessThrowsWhenOrderConditionalUpdateMisses() {
        stubMockSuccessReads(order(ORDER_NO, 7L, OrderStatus.CREATED, 1900L),
                payment(PAYMENT_NO, ORDER_NO, PaymentStatus.INIT, 1900L));
        when(paymentDomainFacade.markSuccessIfInit(PAYMENT_NO)).thenReturn(true);
        when(orderDomainFacade.markPaidIfCreated(ORDER_NO)).thenReturn(false);

        BizException exception = assertThrows(BizException.class,
                () -> facade.mockSuccess(PAYMENT_NO));

        assertEquals(ErrorCode.INVALID_STATUS.getCode(), exception.getCode());
        verify(paymentDomainFacade).markSuccessIfInit(PAYMENT_NO);
        verify(orderDomainFacade).markPaidIfCreated(ORDER_NO);
    }

    @Test
    void mockSuccessMissingOrderLogsErrorAndReturns500NotOrderNotFound() {
        stubCurrentBuyer(7L);
        when(paymentDomainFacade.getByPaymentNoForUpdate(PAYMENT_NO))
                .thenReturn(payment(PAYMENT_NO, ORDER_NO, PaymentStatus.INIT, 1900L));
        when(orderDomainFacade.findByOrderNo(ORDER_NO)).thenReturn(Optional.empty());

        try (LogCapture logs = new LogCapture(PaymentCmdFacadeImpl.class)) {
            BizException exception = assertThrows(BizException.class,
                    () -> facade.mockSuccess(PAYMENT_NO));

            assertEquals(ErrorCode.INTERNAL_ERROR.getCode(), exception.getCode());
            assertEquals(1, logs.events().size());
            ILoggingEvent event = logs.events().get(0);
            assertEquals(Level.ERROR, event.getLevel());
            String message = event.getFormattedMessage();
            assertTrue(message.contains("paymentNo=" + PAYMENT_NO));
            assertTrue(message.contains("orderNo=" + ORDER_NO));
        }

        verify(paymentDomainFacade, never()).markSuccessIfInit(anyString());
        verify(orderDomainFacade, never()).markPaidIfCreated(anyString());
    }

    @Test
    void mockSuccessPropagatesMissingPayment5101BeforeOrderLookup() {
        stubCurrentBuyer(7L);
        when(paymentDomainFacade.getByPaymentNoForUpdate(PAYMENT_NO))
                .thenThrow(new BizException(ErrorCode.PAYMENT_NOT_FOUND));

        BizException exception = assertThrows(BizException.class,
                () -> facade.mockSuccess(PAYMENT_NO));

        assertEquals(ErrorCode.PAYMENT_NOT_FOUND.getCode(), exception.getCode());
        verifyNoInteractions(orderDomainFacade);
    }

    @Test
    void createHasNoTransactionWhileMockSuccessRollsBackOnException() throws Exception {
        assertNull(PaymentCmdFacadeImpl.class.getAnnotation(Transactional.class));
        Method create = PaymentCmdFacadeImpl.class.getMethod("create", CreatePaymentRequest.class);
        assertNull(create.getAnnotation(Transactional.class));

        Method mockSuccess = PaymentCmdFacadeImpl.class.getMethod("mockSuccess", String.class);
        Transactional transactional = mockSuccess.getAnnotation(Transactional.class);
        assertNotNull(transactional);
        assertArrayEquals(new Class<?>[]{Exception.class}, transactional.rollbackFor());
    }

    private void stubCurrentBuyer(long buyerId) {
        when(userAbilityProvider.getDefault()).thenReturn(userAbility);
        BuyerInfo buyer = new BuyerInfo();
        buyer.setBuyerId(buyerId);
        buyer.setStatus(1);
        when(userAbility.currentBuyer()).thenReturn(buyer);
    }

    private void stubMockSuccessReads(Order order, Payment payment) {
        stubCurrentBuyer(7L);
        when(paymentDomainFacade.getByPaymentNoForUpdate(PAYMENT_NO)).thenReturn(payment);
        when(orderDomainFacade.findByOrderNo(ORDER_NO)).thenReturn(Optional.of(order));
    }

    private static void assertParamError(org.junit.jupiter.api.function.Executable executable) {
        BizException exception = assertThrows(BizException.class, executable);
        assertEquals(ErrorCode.PARAM_ERROR.getCode(), exception.getCode());
    }

    private static CreatePaymentRequest paymentRequest(String orderNo) {
        CreatePaymentRequest request = new CreatePaymentRequest();
        request.setOrderNo(orderNo);
        return request;
    }

    private static Order order(String orderNo, long buyerId, OrderStatus status, long amount) {
        Order order = new Order();
        order.setOrderNo(orderNo);
        order.setBuyerId(buyerId);
        order.setStatus(status);
        order.setAmount(amount);
        return order;
    }

    private static Payment payment(String paymentNo, String orderNo, PaymentStatus status, long amount) {
        Payment payment = new Payment();
        payment.setPaymentNo(paymentNo);
        payment.setOrderNo(orderNo);
        payment.setAmount(amount);
        payment.setStatus(status);
        payment.setIdempotentKey(orderNo);
        return payment;
    }
}
