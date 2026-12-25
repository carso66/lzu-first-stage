package com.xingyun.training.pay.infrastructure.repository.payment;

import com.xingyun.training.pay.common.api.ErrorCode;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.model.PaymentStatus;
import com.xingyun.training.pay.domain.model.payment.Payment;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * 运行真实静态 MapStruct 转换器，验证支付单全部往返字段、可空幂等键以及严格状态映射。
 */
class PaymentPOConverterTest {
    /** 支付单所有状态和元数据都要无损往返，一订单一支付单的业务编号不被改写。 */
    @ParameterizedTest
    @EnumSource(PaymentStatus.class)
    void roundTripsEveryFieldAndStatus(PaymentStatus status) {
        Payment payment = validPayment(status);
        PaymentPO po = PaymentPOConverter.INSTANCE.toPO(payment);

        assertEquals(71L, po.getId());
        assertEquals("PAY-71", po.getPaymentNo());
        assertEquals("ORD-71", po.getOrderNo());
        assertEquals(3998L, po.getAmount());
        assertEquals(status.name(), po.getStatus());
        assertEquals("ORD-71", po.getIdempotentKey());
        assertEquals(1000L, po.getCreatedAt());
        assertEquals(2000L, po.getUpdatedAt());
        assertEquals(3, po.getVersion());
        assertEquals(payment, PaymentPOConverter.INSTANCE.toDomain(po));
    }

    /** 幂等键列允许 NULL，转换不能把它替换成空字符串或任何虚构值。 */
    @Test
    void preservesNullableIdempotentKey() {
        Payment payment = validPayment(PaymentStatus.INIT);
        payment.setIdempotentKey(null);

        PaymentPO po = PaymentPOConverter.INSTANCE.toPO(payment);
        assertNull(po.getIdempotentKey());
        assertNull(PaymentPOConverter.INSTANCE.toDomain(po).getIdempotentKey());
    }

    /** MapStruct 对 null 源对象保持 null，不伪造支付单。 */
    @Test
    void preservesNullObjects() {
        assertNull(PaymentPOConverter.INSTANCE.toPO((Payment) null));
        assertNull(PaymentPOConverter.INSTANCE.toDomain((PaymentPO) null));
    }

    /** 缺失、未知或大小写错误的数据库状态属于内部数据损坏，不能回落成 INIT。 */
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"init", "UNKNOWN", " SUCCESS ", "FAILED "})
    void rejectsInvalidStoredStatus(String status) {
        PaymentPO po = PaymentPOConverter.INSTANCE.toPO(validPayment(PaymentStatus.INIT));
        po.setStatus(status);

        BizException error = assertThrows(BizException.class,
                () -> PaymentPOConverter.INSTANCE.toDomain(po));

        assertEquals(ErrorCode.INTERNAL_ERROR.getCode(), error.getCode());
    }

    /** 内部对象缺状态也不能依赖数据库默认值掩盖，写入前直接报内部错误。 */
    @Test
    void rejectsMissingDomainStatusWhenConvertingToPO() {
        Payment payment = validPayment(PaymentStatus.INIT);
        payment.setStatus(null);

        BizException error = assertThrows(BizException.class,
                () -> PaymentPOConverter.INSTANCE.toPO(payment));

        assertEquals(ErrorCode.INTERNAL_ERROR.getCode(), error.getCode());
    }

    /** 构造字段均非默认值的支付单转换夹具。 */
    private Payment validPayment(PaymentStatus status) {
        Payment payment = new Payment();
        payment.setId(71L);
        payment.setPaymentNo("PAY-71");
        payment.setOrderNo("ORD-71");
        payment.setAmount(3998L);
        payment.setStatus(status);
        payment.setIdempotentKey("ORD-71");
        payment.setCreatedAt(1000L);
        payment.setUpdatedAt(2000L);
        payment.setVersion(3);
        return payment;
    }
}
