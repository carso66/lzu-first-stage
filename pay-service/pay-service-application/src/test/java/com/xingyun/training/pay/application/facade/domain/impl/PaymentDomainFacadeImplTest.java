package com.xingyun.training.pay.application.facade.domain.impl;

import com.xingyun.training.pay.common.api.ErrorCode;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.domain.model.payment.Payment;
import com.xingyun.training.pay.domain.repository.PaymentRepository;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 支付领域门面的纯单元测试：验证仓储委托、5101 业务码、唯一冲突不被吞掉及 save 的事务标记。
 * 真实代理提交/回滚与行锁保持到事务结束由后续 Spring 集成测试验证，本测试不宣称这些已通过。
 */
class PaymentDomainFacadeImplTest {

    private final PaymentRepository paymentRepository = mock(PaymentRepository.class);
    private final PaymentDomainFacadeImpl facade = new PaymentDomainFacadeImpl(paymentRepository);

    @Test
    void saveDelegatesPaymentToRepository() {
        Payment payment = new Payment();
        when(paymentRepository.save(payment)).thenReturn(payment);

        assertSame(payment, facade.save(payment));
        verify(paymentRepository).save(payment);
    }

    /** 唯一冲突必须从事务代理抛出给外层 Cmd 捕获重查，门面不能吃掉。 */
    @Test
    void saveLetsDuplicateKeyExceptionEscape() {
        Payment payment = new Payment();
        DuplicateKeyException duplicate = new DuplicateKeyException("uk_payment_order");
        when(paymentRepository.save(payment)).thenThrow(duplicate);

        DuplicateKeyException thrown =
                assertThrows(DuplicateKeyException.class, () -> facade.save(payment));

        assertSame(duplicate, thrown);
    }

    /** 只核验注解声明；代理实际开启/回滚事务留给第 10 步真实 Spring 事务测试。 */
    @Test
    void saveDeclaresRollbackForExceptionTransaction() throws NoSuchMethodException {
        assertNull(PaymentDomainFacadeImpl.class.getAnnotation(Transactional.class));
        Transactional transactional = PaymentDomainFacadeImpl.class
                .getMethod("save", Payment.class).getAnnotation(Transactional.class);

        assertNotNull(transactional);
        assertTrue(Arrays.asList(transactional.rollbackFor()).contains(Exception.class));
    }

    @Test
    void getByPaymentNoReturnsLoadedPayment() {
        Payment payment = new Payment();
        when(paymentRepository.findByPaymentNo("PAY-1")).thenReturn(Optional.of(payment));

        assertSame(payment, facade.getByPaymentNo("PAY-1"));
    }

    @Test
    void getByPaymentNoConvertsEmptyToPaymentNotFound() {
        when(paymentRepository.findByPaymentNo("PAY-NONE")).thenReturn(Optional.empty());

        BizException exception =
                assertThrows(BizException.class, () -> facade.getByPaymentNo("PAY-NONE"));

        assertEquals(ErrorCode.PAYMENT_NOT_FOUND.getCode(), exception.getCode());
        verify(paymentRepository).findByPaymentNo("PAY-NONE");
    }

    @Test
    void getByPaymentNoForUpdateReturnsLoadedPayment() {
        Payment payment = new Payment();
        when(paymentRepository.findByPaymentNoForUpdate("PAY-1")).thenReturn(Optional.of(payment));

        assertSame(payment, facade.getByPaymentNoForUpdate("PAY-1"));
        verify(paymentRepository).findByPaymentNoForUpdate("PAY-1");
    }

    @Test
    void getByPaymentNoForUpdateConvertsEmptyToPaymentNotFound() {
        when(paymentRepository.findByPaymentNoForUpdate("PAY-NONE")).thenReturn(Optional.empty());

        BizException exception =
                assertThrows(BizException.class, () -> facade.getByPaymentNoForUpdate("PAY-NONE"));

        assertEquals(ErrorCode.PAYMENT_NOT_FOUND.getCode(), exception.getCode());
        verify(paymentRepository).findByPaymentNoForUpdate("PAY-NONE");
    }

    @Test
    void findByOrderNoKeepsEmptyAndPresentSemantics() {
        Optional<Payment> empty = Optional.empty();
        Payment payment = new Payment();
        Optional<Payment> present = Optional.of(payment);
        when(paymentRepository.findByOrderNo("ORD-NONE")).thenReturn(empty);
        when(paymentRepository.findByOrderNo("ORD-1")).thenReturn(present);

        assertSame(empty, facade.findByOrderNo("ORD-NONE"));
        assertSame(present, facade.findByOrderNo("ORD-1"));
        assertSame(payment, facade.findByOrderNo("ORD-1").orElseThrow());
    }

    @Test
    void markSuccessIfInitReturnsConditionalUpdateResult() {
        when(paymentRepository.markSuccessIfInit("PAY-YES")).thenReturn(true);
        when(paymentRepository.markSuccessIfInit("PAY-NO")).thenReturn(false);

        assertTrue(facade.markSuccessIfInit("PAY-YES"));
        assertFalse(facade.markSuccessIfInit("PAY-NO"));
    }
}
