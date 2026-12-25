package com.xingyun.training.pay.infrastructure.db.repository;

import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import com.xingyun.training.pay.domain.aggregate.payment.root.Payment;
import com.xingyun.training.pay.infrastructure.db.entity.PaymentPO;
import com.xingyun.training.pay.infrastructure.db.mapper.PaymentMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

/**
 * <p> @description 验证支付单新增边界与唯一键冲突传播。
 *
 * @author : 李松岩
 * @date : 2026-12-24
 **/
@ExtendWith(MockitoExtension.class)
class PaymentRepositoryImplTest {

    @Mock
    private PaymentMapper paymentMapper;
    @InjectMocks
    private PaymentRepositoryImpl repository;

    @Test
    void shouldRejectAnExistingPaymentWithoutWriting() {
        // Arrange
        Payment payment = new Payment();
        payment.setId(1L);

        // Act
        BizException exception = assertThrows(BizException.class, () -> repository.save(payment));

        // Assert
        assertEquals(PayServiceErrorCode.PARAM_ERROR, exception.getErrorCode());
        verifyNoInteractions(paymentMapper);
    }

    @Test
    void shouldPropagateDuplicateKeyWithoutMutatingPayment() {
        // Arrange
        Payment payment = new Payment();
        DuplicateKeyException duplicateKey = new DuplicateKeyException("uk_payment_order");
        when(paymentMapper.insert(any(PaymentPO.class))).thenThrow(duplicateKey);

        // Act
        DuplicateKeyException exception = assertThrows(DuplicateKeyException.class, () -> repository.save(payment));

        // Assert
        assertSame(duplicateKey, exception);
        assertNull(payment.getId());
        assertNull(payment.getPaymentInfo().getStatus());
        verify(paymentMapper).insert(any(PaymentPO.class));
        verifyNoMoreInteractions(paymentMapper);
    }
}
