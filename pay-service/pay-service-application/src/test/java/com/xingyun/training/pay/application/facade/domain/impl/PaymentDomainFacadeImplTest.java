package com.xingyun.training.pay.application.facade.domain.impl;

import com.xingyun.training.pay.common.enums.payment.PaymentStatusEnum;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import com.xingyun.training.pay.domain.aggregate.payment.repository.PaymentRepository;
import com.xingyun.training.pay.domain.aggregate.payment.root.Payment;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * <p> @description 验证支付门面的查重、缺失映射及条件更新边界。
 *
 * @author : 李松岩
 * @date : 2026-12-24
 **/
@ExtendWith(MockitoExtension.class)
class PaymentDomainFacadeImplTest {

    private static final String PAYMENT_NO = "PAY-TEST";
    private static final String ORDER_NO = "ORD-TEST";

    @Mock
    private PaymentRepository repository;
    @InjectMocks
    private PaymentDomainFacadeImpl facade;

    @Test
    void distinguishesMissingPaymentFromAnOrderWithoutPayment() {
        // Arrange
        when(repository.findByOrderNoForUpdate(ORDER_NO)).thenReturn(Optional.empty());
        when(repository.findByPaymentNo(PAYMENT_NO)).thenReturn(Optional.empty());
        when(repository.findByPaymentNoAndOrderNoForUpdate(PAYMENT_NO, ORDER_NO)).thenReturn(Optional.empty());

        // Act
        Optional<Payment> pendingCreation = facade.findByOrderNoForUpdate(ORDER_NO);
        BizException detail = assertThrows(BizException.class, () -> facade.getByPaymentNo(PAYMENT_NO));
        BizException locked = assertThrows(BizException.class,
                () -> facade.lockByPaymentNoAndOrderNo(PAYMENT_NO, ORDER_NO));

        // Assert
        assertTrue(pendingCreation.isEmpty());
        assertEquals(PayServiceErrorCode.PAYMENT_NOT_FOUND, detail.getErrorCode());
        assertEquals(PayServiceErrorCode.PAYMENT_NOT_FOUND, locked.getErrorCode());
        verify(repository).findByOrderNoForUpdate(ORDER_NO);
        verify(repository).findByPaymentNoAndOrderNoForUpdate(PAYMENT_NO, ORDER_NO);
    }

    @Test
    void updatesPaymentAndTimestampAfterSuccessfulWrite() {
        // Arrange
        Payment payment = payment(PaymentStatusEnum.INIT);
        when(repository.markSuccess(eq(PAYMENT_NO), eq(ORDER_NO), anyLong())).thenReturn(1);
        ArgumentCaptor<Long> timestamp = ArgumentCaptor.forClass(Long.class);

        // Act
        facade.markSuccess(payment);

        // Assert
        verify(repository).markSuccess(eq(PAYMENT_NO), eq(ORDER_NO), timestamp.capture());
        assertEquals(PaymentStatusEnum.SUCCESS, payment.getPaymentInfo().getStatus());
        assertEquals(timestamp.getValue(), payment.getUpdatedAt());
    }

    @Test
    void keepsPaymentUnchangedWhenConditionalWriteFails() {
        // Arrange
        Payment payment = payment(PaymentStatusEnum.INIT);
        when(repository.markFailed(eq(PAYMENT_NO), eq(ORDER_NO), anyLong())).thenReturn(0);

        // Act
        BizException error = assertThrows(BizException.class, () -> facade.markFailed(payment));

        // Assert
        assertEquals(PayServiceErrorCode.INVALID_STATUS, error.getErrorCode());
        assertEquals(PaymentStatusEnum.INIT, payment.getPaymentInfo().getStatus());
        assertEquals(1L, payment.getUpdatedAt());
        verify(repository).markFailed(eq(PAYMENT_NO), eq(ORDER_NO), anyLong());
    }

    @Test
    void rejectsTerminalPaymentWithoutWriting() {
        // Arrange
        Payment payment = payment(PaymentStatusEnum.FAILED);

        // Act
        BizException update = assertThrows(BizException.class, () -> facade.markSuccess(payment));
        BizException save = assertThrows(BizException.class, () -> facade.save(payment));

        // Assert
        assertEquals(PayServiceErrorCode.INVALID_STATUS, update.getErrorCode());
        assertEquals(PayServiceErrorCode.INVALID_STATUS, save.getErrorCode());
        assertEquals(PaymentStatusEnum.FAILED, payment.getPaymentInfo().getStatus());
        verifyNoInteractions(repository);
    }

    private Payment payment(PaymentStatusEnum status) {
        Payment payment = new Payment();
        payment.getPaymentInfo().setPaymentNo(PAYMENT_NO);
        payment.getPaymentInfo().setOrderNo(ORDER_NO);
        payment.getPaymentInfo().setStatus(status);
        payment.setUpdatedAt(1L);
        return payment;
    }
}
