package com.xingyun.training.pay.domain.service;

import com.xingyun.training.pay.common.api.ErrorCode;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.model.PaymentStatus;
import com.xingyun.training.pay.domain.model.payment.Payment;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullSource;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 验证支付单复用和成功回调的状态判断。
 * <p>W3 本轮第 9 步新增。
 *
 * @author 唐荣君
 * @date 2026-12-25
 */
class PaymentDomainServiceTest {

    @Test
    void initPaymentCanBeReusedAndNeedsItsFirstSuccessUpdate() {
        // Arrange
        Payment payment = payment(PaymentStatus.INIT);

        // Act
        assertDoesNotThrow(() -> PaymentDomainService.requireInitial(payment));
        boolean update = PaymentDomainService.needsSuccessUpdate(payment);

        // Assert
        assertTrue(update);
        assertEquals(PaymentStatus.INIT, payment.getStatus());
    }

    @Test
    void successfulPaymentDoesNotNeedAnotherWrite() {
        // Arrange
        Payment payment = payment(PaymentStatus.SUCCESS);

        // Act
        boolean update = PaymentDomainService.needsSuccessUpdate(payment);

        // Assert
        assertFalse(update);
        assertEquals(PaymentStatus.SUCCESS, payment.getStatus());
    }

    @ParameterizedTest
    @NullSource
    @EnumSource(value = PaymentStatus.class, names = {"SUCCESS", "FAILED"})
    void rejectsReuseOfNonInitialPayment(PaymentStatus status) {
        // Arrange
        Payment payment = payment(status);

        // Act
        BizException error = assertThrows(BizException.class, () -> PaymentDomainService.requireInitial(payment));

        // Assert
        assertEquals(ErrorCode.INVALID_STATUS.getCode(), error.getCode());
        assertEquals(status, payment.getStatus());
    }

    @ParameterizedTest
    @NullSource
    @EnumSource(value = PaymentStatus.class, names = "FAILED")
    void rejectsSuccessCallbackForIllegalStatus(PaymentStatus status) {
        // Arrange
        Payment payment = payment(status);

        // Act
        BizException error = assertThrows(BizException.class, () -> PaymentDomainService.needsSuccessUpdate(payment));

        // Assert
        assertEquals(ErrorCode.INVALID_STATUS.getCode(), error.getCode());
        assertEquals(status, payment.getStatus());
    }

    /** 生成待检查的支付单。 */
    private static Payment payment(PaymentStatus status) {
        Payment payment = new Payment();
        payment.setStatus(status);
        return payment;
    }
}
