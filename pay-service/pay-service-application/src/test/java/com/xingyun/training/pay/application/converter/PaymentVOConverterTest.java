package com.xingyun.training.pay.application.converter;

import com.xingyun.training.pay.application.domain.response.payment.PaymentResponseVO;
import com.xingyun.training.pay.client.response.PaymentResponse;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * 验证支付响应转换器只做字段复制，不重新判断或改写支付状态。
 */
class PaymentVOConverterTest {

    /** paymentNo、orderNo、amount、status 全部原样进入 HTTP VO。 */
    @Test
    void copiesAllPaymentFields() {
        PaymentResponse response = new PaymentResponse();
        response.setPaymentNo("PAY-01");
        response.setOrderNo("ORD-70");
        response.setAmount(3998L);
        response.setStatus("SUCCESS");

        PaymentResponseVO vo = PaymentVOConverter.INSTANCE.toVO(response);

        assertEquals("PAY-01", vo.getPaymentNo());
        assertEquals("ORD-70", vo.getOrderNo());
        assertEquals(3998L, vo.getAmount());
        assertEquals("SUCCESS", vo.getStatus());
    }

    /** null 对象与空对象的字段均保持 null；转换器不替用例补 INIT 状态或零金额。 */
    @Test
    void preservesNullsWithoutDefaultStatus() {
        assertNull(PaymentVOConverter.INSTANCE.toVO(null));

        PaymentResponseVO vo = PaymentVOConverter.INSTANCE.toVO(new PaymentResponse());

        assertNull(vo.getPaymentNo());
        assertNull(vo.getOrderNo());
        assertNull(vo.getAmount());
        assertNull(vo.getStatus());
    }
}
