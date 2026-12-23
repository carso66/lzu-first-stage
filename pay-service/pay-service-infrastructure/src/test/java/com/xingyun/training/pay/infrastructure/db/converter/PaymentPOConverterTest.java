package com.xingyun.training.pay.infrastructure.db.converter;

import com.xingyun.training.pay.common.enums.payment.PaymentStatusEnum;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import com.xingyun.training.pay.domain.aggregate.payment.root.Payment;
import com.xingyun.training.pay.infrastructure.db.entity.PaymentPO;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * <p> @description 验证支付单字段映射、可空字段和状态编码解析。
 *
 * @author : 李松岩
 * @date : 2026-12-24
 **/
class PaymentPOConverterTest {

    private final PaymentPOConverter converter = PaymentPOConverter.INSTANCE;

    @Test
    void shouldRoundTripPaymentFields() {
        // Arrange
        PaymentPO po = new PaymentPO();
        po.setId(13L);
        po.setPaymentNo("PAY-CONVERTER");
        po.setOrderNo("ORD-CONVERTER");
        po.setAmount(4500L);
        po.setStatus("SUCCESS");
        po.setIdempotentKey("legacy-key");
        po.setCreatedAt(1000L);
        po.setUpdatedAt(2000L);
        po.setVersion(2);

        // Act
        Payment payment = converter.toDomain(po);
        PaymentPO restored = converter.toPO(payment);

        // Assert
        assertEquals(PaymentStatusEnum.SUCCESS, payment.getPaymentInfo().getStatus());
        assertEquals("legacy-key", payment.getPaymentInfo().getIdempotentKey());
        assertEquals(po, restored);
    }

    @Test
    void shouldHandleNullInputsAndAbsentDomainStatus() {
        // Arrange
        Payment emptyPayment = new Payment();
        Payment paymentWithoutInfo = new Payment();
        paymentWithoutInfo.setPaymentInfo(null);

        // Act
        PaymentPO empty = converter.toPO(emptyPayment);
        PaymentPO withoutInfo = converter.toPO(paymentWithoutInfo);

        // Assert
        assertNull(converter.toPO(null));
        assertNull(converter.toDomain(null));
        assertNull(converter.toPaymentInfo(null));
        assertNull(empty.getStatus());
        assertNull(empty.getIdempotentKey());
        assertNull(withoutInfo.getPaymentNo());
    }

    @Test
    void shouldRejectInvalidStoredStatus() {
        // Arrange
        PaymentPO po = new PaymentPO();
        po.setStatus("UNKNOWN");

        // Act
        BizException exception = assertThrows(BizException.class, () -> converter.toDomain(po));

        // Assert
        assertEquals(PayServiceErrorCode.PARAM_ERROR, exception.getErrorCode());
    }
}
