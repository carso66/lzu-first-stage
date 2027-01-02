package com.xingyun.training.pay.application.facade.domain.impl;

import com.xingyun.training.pay.common.enums.payment.PaymentStatus;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import com.xingyun.training.pay.domain.aggregate.payment.repository.PaymentRepository;
import com.xingyun.training.pay.domain.aggregate.payment.root.Payment;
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
 * <p> @description 支付单域门面实现单元测试（Mockito，不启动 Spring）。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
class PaymentDomainFacadeImplTest {

    private final PaymentRepository paymentRepository = mock(PaymentRepository.class);
    private final PaymentDomainFacadeImpl paymentDomainFacade = new PaymentDomainFacadeImpl(paymentRepository);

    private Payment payment(PaymentStatus status) {
        Payment payment = new Payment();
        payment.setPaymentNo("P001");
        payment.setOrderNo("O001");
        payment.setAmount(1000L);
        payment.setStatus(status);
        payment.setIdempotentKey("O001");
        return payment;
    }

    @Test
    void createPayment_shouldReuseExistingInitPayment() {
        Payment init = payment(PaymentStatus.INIT);
        when(paymentRepository.findByOrderNo("O001")).thenReturn(Optional.of(init));
        Payment result = paymentDomainFacade.createPayment("O001", 1000L);
        assertSame(init, result);
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void createPayment_shouldThrowDuplicatePayWhenExistingSuccess() {
        when(paymentRepository.findByOrderNo("O001")).thenReturn(Optional.of(payment(PaymentStatus.SUCCESS)));
        BizException ex = assertThrows(BizException.class, () -> paymentDomainFacade.createPayment("O001", 1000L));
        assertEquals(PayServiceErrorCode.DUPLICATE_PAY.getCode(), ex.getCode());
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void createPayment_shouldSaveNewPaymentWhenAbsent() {
        when(paymentRepository.findByOrderNo("O001")).thenReturn(Optional.empty());
        when(paymentRepository.save(any(Payment.class))).thenAnswer(inv -> inv.getArgument(0));
        Payment result = paymentDomainFacade.createPayment("O001", 1000L);
        assertEquals(PaymentStatus.INIT, result.getStatus());
        assertEquals("O001", result.getOrderNo());
        assertEquals(1000L, result.getAmount());
        assertEquals("O001", result.getIdempotentKey());
        verify(paymentRepository).save(any(Payment.class));
    }

    @Test
    void getPayment_shouldReturnPaymentWhenFound() {
        Payment p = payment(PaymentStatus.INIT);
        when(paymentRepository.findByPaymentNo("P001")).thenReturn(Optional.of(p));
        assertSame(p, paymentDomainFacade.getPayment("P001"));
    }

    @Test
    void getPayment_shouldThrowPaymentNotFoundWhenAbsent() {
        when(paymentRepository.findByPaymentNo("P001")).thenReturn(Optional.empty());
        BizException ex = assertThrows(BizException.class, () -> paymentDomainFacade.getPayment("P001"));
        assertEquals(PayServiceErrorCode.PAYMENT_NOT_FOUND.getCode(), ex.getCode());
    }

    @Test
    void markSuccess_shouldUpdateInitToSuccess() {
        when(paymentRepository.findByPaymentNo("P001")).thenReturn(Optional.of(payment(PaymentStatus.INIT)));
        when(paymentRepository.updateStatus("P001", PaymentStatus.INIT, PaymentStatus.SUCCESS)).thenReturn(true);
        assertTrue(paymentDomainFacade.markSuccess("P001"));
        verify(paymentRepository).updateStatus("P001", PaymentStatus.INIT, PaymentStatus.SUCCESS);
    }

    @Test
    void markSuccess_shouldReturnIdempotentlyWhenAlreadySuccess() {
        when(paymentRepository.findByPaymentNo("P001")).thenReturn(Optional.of(payment(PaymentStatus.SUCCESS)));
        assertTrue(paymentDomainFacade.markSuccess("P001"));
        verify(paymentRepository, never()).updateStatus(anyString(), any(PaymentStatus.class), any(PaymentStatus.class));
    }

    @Test
    void markSuccess_shouldThrowInvalidStatusWhenFailed() {
        when(paymentRepository.findByPaymentNo("P001")).thenReturn(Optional.of(payment(PaymentStatus.FAILED)));
        BizException ex = assertThrows(BizException.class, () -> paymentDomainFacade.markSuccess("P001"));
        assertEquals(PayServiceErrorCode.INVALID_STATUS.getCode(), ex.getCode());
        verify(paymentRepository, never()).updateStatus(anyString(), any(PaymentStatus.class), any(PaymentStatus.class));
    }

    @Test
    void markSuccess_shouldThrowInvalidStatusWhenUpdateAffectsZeroRow() {
        when(paymentRepository.findByPaymentNo("P001")).thenReturn(Optional.of(payment(PaymentStatus.INIT)));
        when(paymentRepository.updateStatus("P001", PaymentStatus.INIT, PaymentStatus.SUCCESS)).thenReturn(false);
        BizException ex = assertThrows(BizException.class, () -> paymentDomainFacade.markSuccess("P001"));
        assertEquals(PayServiceErrorCode.INVALID_STATUS.getCode(), ex.getCode());
    }
}
