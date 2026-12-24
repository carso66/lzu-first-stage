package com.xingyun.training.pay.application.facade.cmd.impl;

import com.xingyun.training.pay.application.config.UserContextHolder;
import com.xingyun.training.pay.application.facade.domain.OrderDomainFacade;
import com.xingyun.training.pay.application.facade.domain.PaymentDomainFacade;
import com.xingyun.training.pay.client.domain.request.payment.CreatePaymentRequest;
import com.xingyun.training.pay.client.domain.response.payment.PaymentResponse;
import com.xingyun.training.pay.common.enums.order.OrderStatusEnum;
import com.xingyun.training.pay.common.enums.payment.PaymentChannelEnum;
import com.xingyun.training.pay.common.enums.payment.PaymentStatusEnum;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import com.xingyun.training.pay.domain.aggregate.account.valueobject.UserContext;
import com.xingyun.training.pay.domain.aggregate.order.root.Order;
import com.xingyun.training.pay.domain.aggregate.payment.root.Payment;
import com.xingyun.training.pay.domain.service.PaymentDomainService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.SimpleTransactionStatus;

import java.sql.SQLException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * <p> @description 验证支付建单、唯一键冲突恢复和回调的加锁编排。
 *
 * @author : 李松岩
 * @date : 2026-12-24
 **/
@ExtendWith(MockitoExtension.class)
class PaymentCmdFacadeImplTest {

    private static final long ACCOUNT_ID = 100L;
    private static final String ORDER_NO = "ORD-TEST";
    private static final String PAYMENT_NO = "PAY-TEST";

    @Mock
    private OrderDomainFacade orders;
    @Mock
    private PaymentDomainFacade payments;
    @Mock
    private PlatformTransactionManager transactions;
    private PaymentCmdFacadeImpl facade;

    @BeforeEach
    void setUp() {
        UserContextHolder.set(new UserContext(ACCOUNT_ID, 23L, "BUYER", "买家"));
        facade = new PaymentCmdFacadeImpl(orders, payments, transactions);
    }

    @AfterEach
    void tearDown() {
        UserContextHolder.clear();
    }

    @Test
    void createsPaymentUsingLockedOrderAmount() {
        // Arrange
        when(orders.lockByOrderNoAndAccountId(ORDER_NO, ACCOUNT_ID)).thenReturn(order(OrderStatusEnum.CREATED));
        when(payments.findByOrderNoForUpdate(ORDER_NO)).thenReturn(Optional.empty());
        when(payments.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        SimpleTransactionStatus transaction = beginTransaction();

        // Act
        PaymentResponse response = facade.create(request());

        // Assert
        assertTrue(response.getPaymentNo().matches("PAY[0-9a-f]{32}"));
        assertEquals(ORDER_NO, response.getOrderNo());
        assertEquals(4500L, response.getAmount());
        assertEquals("INIT", response.getStatus());
        InOrder calls = inOrder(orders, payments, transactions);
        calls.verify(orders).lockByOrderNoAndAccountId(ORDER_NO, ACCOUNT_ID);
        calls.verify(payments).findByOrderNoForUpdate(ORDER_NO);
        calls.verify(payments).save(any());
        calls.verify(transactions).commit(transaction);
    }

    @Test
    void reusesInitWithoutInsertingOrUpdatingPayment() {
        // Arrange
        when(orders.lockByOrderNoAndAccountId(ORDER_NO, ACCOUNT_ID)).thenReturn(order(OrderStatusEnum.CREATED));
        when(payments.findByOrderNoForUpdate(ORDER_NO)).thenReturn(Optional.of(payment(PaymentStatusEnum.INIT)));
        SimpleTransactionStatus transaction = beginTransaction();

        // Act
        PaymentResponse response = facade.create(request());

        // Assert
        assertEquals(PAYMENT_NO, response.getPaymentNo());
        assertEquals("INIT", response.getStatus());
        verify(payments, never()).save(any());
        verify(payments, never()).markSuccess(any());
        verify(payments, never()).markFailed(any());
        verify(transactions).commit(transaction);
    }

    @Test
    void rejectsPaidOrderBeforeSearchingForPayment() {
        // Arrange
        when(orders.lockByOrderNoAndAccountId(ORDER_NO, ACCOUNT_ID)).thenReturn(order(OrderStatusEnum.PAID));
        SimpleTransactionStatus transaction = beginTransaction();

        // Act
        BizException error = assertThrows(BizException.class, () -> facade.create(request()));

        // Assert
        assertEquals(PayServiceErrorCode.DUPLICATE_PAY, error.getErrorCode());
        verify(transactions).rollback(transaction);
        verifyNoInteractions(payments);
    }

    @Test
    void rejectsUnsupportedChannelBeforeStartingTransaction() {
        // Arrange
        CreatePaymentRequest request = request();
        request.setChannel("REAL");

        // Act
        BizException error = assertThrows(BizException.class, () -> facade.create(request));

        // Assert
        assertEquals(PayServiceErrorCode.PARAM_ERROR, error.getErrorCode());
        verifyNoInteractions(transactions, orders, payments);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "Duplicate entry 'ORD-TEST' for key 'payment.uk_payment_order'",
            "Unique index or primary key violation: \"public.uk_payment_order ON public.payment(order_no)\""
    })
    void rollsBackOrderIndexConflictBeforeReusingPayment(String databaseMessage) {
        // Arrange
        SimpleTransactionStatus failing = new SimpleTransactionStatus();
        SimpleTransactionStatus recovery = new SimpleTransactionStatus();
        when(transactions.getTransaction(any(TransactionDefinition.class))).thenAnswer(invocation -> {
            TransactionDefinition definition = invocation.getArgument(0);
            assertEquals(TransactionDefinition.PROPAGATION_REQUIRES_NEW, definition.getPropagationBehavior());
            return failing;
        }).thenReturn(recovery);
        when(orders.lockByOrderNoAndAccountId(ORDER_NO, ACCOUNT_ID)).thenReturn(order(OrderStatusEnum.CREATED));
        when(payments.findByOrderNoForUpdate(ORDER_NO))
                .thenReturn(Optional.empty(), Optional.of(payment(PaymentStatusEnum.INIT)));
        when(payments.save(any())).thenThrow(conflict(databaseMessage));

        // Act
        PaymentResponse response = facade.create(request());

        // Assert
        assertEquals(PAYMENT_NO, response.getPaymentNo());
        InOrder calls = inOrder(transactions, orders, payments);
        calls.verify(payments).save(any());
        calls.verify(transactions).rollback(failing);
        calls.verify(transactions).getTransaction(any(TransactionDefinition.class));
        calls.verify(orders).lockByOrderNoAndAccountId(ORDER_NO, ACCOUNT_ID);
        calls.verify(payments).findByOrderNoForUpdate(ORDER_NO);
        calls.verify(transactions).commit(recovery);
        verify(payments, times(1)).save(any());
    }

    @Test
    void mapsPaymentNumberConflictWithoutRetryingEvenWhenValueContainsOrderIndexName() {
        // Arrange
        when(orders.lockByOrderNoAndAccountId(ORDER_NO, ACCOUNT_ID)).thenReturn(order(OrderStatusEnum.CREATED));
        when(payments.findByOrderNoForUpdate(ORDER_NO)).thenReturn(Optional.empty());
        when(payments.save(any())).thenThrow(conflict("Duplicate entry 'uk_payment_order' for key 'payment.uk_payment_no'"));
        SimpleTransactionStatus transaction = beginTransaction();

        // Act
        BizException error = assertThrows(BizException.class, () -> facade.create(request()));

        // Assert
        assertEquals(PayServiceErrorCode.CONFLICT, error.getErrorCode());
        verify(transactions).rollback(transaction);
        verify(transactions).getTransaction(any(TransactionDefinition.class));
    }

    @Test
    void callbackUpdatesBothAggregatesUsingLockedPayment() {
        // Arrange
        UserContextHolder.clear();
        Order order = prepareCallback(OrderStatusEnum.CREATED, PaymentStatusEnum.INIT);
        Payment payment = payment(PaymentStatusEnum.INIT);
        when(payments.lockByPaymentNoAndOrderNo(PAYMENT_NO, ORDER_NO)).thenReturn(payment);
        doAnswer(invocation -> {
            PaymentDomainService.markSuccess(payment);
            return null;
        }).when(payments).markSuccess(payment);

        // Act
        PaymentResponse response = facade.mockSuccess(PAYMENT_NO);

        // Assert
        assertEquals("SUCCESS", response.getStatus());
        InOrder calls = inOrder(payments, orders);
        calls.verify(payments).getByPaymentNo(PAYMENT_NO);
        calls.verify(orders).lockByOrderNo(ORDER_NO);
        calls.verify(payments).lockByPaymentNoAndOrderNo(PAYMENT_NO, ORDER_NO);
        calls.verify(payments).markSuccess(payment);
        calls.verify(orders).markPaid(order);
    }

    @Test
    void duplicateCallbackReusesLockedSuccessWithoutWriting() {
        // Arrange
        prepareCallback(OrderStatusEnum.PAID, PaymentStatusEnum.SUCCESS);

        // Act
        PaymentResponse response = facade.mockSuccess(PAYMENT_NO);

        // Assert
        assertEquals(PAYMENT_NO, response.getPaymentNo());
        assertEquals("SUCCESS", response.getStatus());
        verify(payments, never()).markSuccess(any());
        verify(orders, never()).markPaid(any());
    }

    @Test
    void failedPaymentCallbackDoesNotUpdateEitherAggregate() {
        // Arrange
        prepareCallback(OrderStatusEnum.CREATED, PaymentStatusEnum.FAILED);

        // Act
        BizException error = assertThrows(BizException.class, () -> facade.mockSuccess(PAYMENT_NO));

        // Assert
        assertEquals(PayServiceErrorCode.INVALID_STATUS, error.getErrorCode());
        verify(payments, never()).markSuccess(any());
        verify(orders, never()).markPaid(any());
    }

    private Order prepareCallback(OrderStatusEnum orderStatus, PaymentStatusEnum lockedStatus) {
        Order order = order(orderStatus);
        when(payments.getByPaymentNo(PAYMENT_NO)).thenReturn(payment(PaymentStatusEnum.INIT));
        when(orders.lockByOrderNo(ORDER_NO)).thenReturn(order);
        when(payments.lockByPaymentNoAndOrderNo(PAYMENT_NO, ORDER_NO)).thenReturn(payment(lockedStatus));
        return order;
    }

    private SimpleTransactionStatus beginTransaction() {
        SimpleTransactionStatus transaction = new SimpleTransactionStatus();
        when(transactions.getTransaction(any(TransactionDefinition.class))).thenReturn(transaction);
        return transaction;
    }

    private CreatePaymentRequest request() {
        CreatePaymentRequest request = new CreatePaymentRequest();
        request.setOrderNo(ORDER_NO);
        request.setChannel(PaymentChannelEnum.MOCK_CODE);
        return request;
    }

    private Order order(OrderStatusEnum status) {
        Order order = new Order();
        order.getOrderInfo().setOrderNo(ORDER_NO);
        order.getOrderInfo().setAmount(4500L);
        order.getOrderInfo().setStatus(status);
        return order;
    }

    private Payment payment(PaymentStatusEnum status) {
        Payment payment = new Payment();
        payment.getPaymentInfo().setPaymentNo(PAYMENT_NO);
        payment.getPaymentInfo().setOrderNo(ORDER_NO);
        payment.getPaymentInfo().setAmount(4500L);
        payment.getPaymentInfo().setStatus(status);
        return payment;
    }

    private DuplicateKeyException conflict(String databaseMessage) {
        return new DuplicateKeyException("unique constraint", new SQLException(databaseMessage));
    }
}
