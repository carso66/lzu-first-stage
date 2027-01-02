package com.xingyun.training.pay.infrastructure.db.converter;

import com.xingyun.training.pay.common.enums.payment.PaymentStatus;
import com.xingyun.training.pay.domain.aggregate.payment.root.Payment;
import com.xingyun.training.pay.infrastructure.db.entity.PaymentPO;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * <p> @description 支付单聚合根与支付单表 PO 转换器单元测试。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
class PaymentPOConverterTest {

    @Test
    void toPO_shouldMapAllFields() {
        Payment payment = new Payment();
        payment.setId(1L);
        payment.setPaymentNo("P001");
        payment.setOrderNo("O001");
        payment.setAmount(5000L);
        payment.setStatus(PaymentStatus.INIT);
        payment.setIdempotentKey("key-1");
        payment.setCreatedAt(1000L);
        payment.setUpdatedAt(2000L);
        payment.setVersion(0);

        PaymentPO po = PaymentPOConverter.INSTANCE.toPO(payment);

        assertEquals(1L, po.getId());
        assertEquals("P001", po.getPaymentNo());
        assertEquals("O001", po.getOrderNo());
        assertEquals(5000L, po.getAmount());
        assertEquals("INIT", po.getStatus());
        assertEquals("key-1", po.getIdempotentKey());
        assertEquals(1000L, po.getCreatedAt());
        assertEquals(2000L, po.getUpdatedAt());
        assertEquals(0, po.getVersion());
    }

    @Test
    void toPO_shouldMapNullStatusToNull() {
        Payment payment = new Payment();
        payment.setStatus(null);

        PaymentPO po = PaymentPOConverter.INSTANCE.toPO(payment);

        assertNull(po.getStatus());
    }

    @Test
    void toPO_shouldReturnNullWhenInputNull() {
        assertNull(PaymentPOConverter.INSTANCE.toPO(null));
    }

    @Test
    void toDomain_shouldMapAllFields() {
        PaymentPO po = new PaymentPO();
        po.setId(1L);
        po.setPaymentNo("P001");
        po.setOrderNo("O001");
        po.setAmount(5000L);
        po.setStatus("SUCCESS");
        po.setIdempotentKey("key-1");
        po.setCreatedAt(1000L);
        po.setUpdatedAt(2000L);
        po.setVersion(1);

        Payment payment = PaymentPOConverter.INSTANCE.toDomain(po);

        assertEquals(1L, payment.getId());
        assertEquals("P001", payment.getPaymentNo());
        assertEquals("O001", payment.getOrderNo());
        assertEquals(5000L, payment.getAmount());
        assertEquals(PaymentStatus.SUCCESS, payment.getStatus());
        assertEquals("key-1", payment.getIdempotentKey());
        assertEquals(1000L, payment.getCreatedAt());
        assertEquals(2000L, payment.getUpdatedAt());
        assertEquals(1, payment.getVersion());
    }

    @Test
    void toDomain_shouldMapNullStatusToNull() {
        PaymentPO po = new PaymentPO();
        po.setStatus(null);

        Payment payment = PaymentPOConverter.INSTANCE.toDomain(po);

        assertNull(payment.getStatus());
    }

    @Test
    void toDomain_shouldReturnNullWhenInputNull() {
        assertNull(PaymentPOConverter.INSTANCE.toDomain(null));
    }
}
