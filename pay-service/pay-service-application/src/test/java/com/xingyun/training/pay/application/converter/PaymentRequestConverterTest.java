package com.xingyun.training.pay.application.converter;

import com.xingyun.training.pay.application.domain.request.payment.CreatePaymentRequestVO;
import com.xingyun.training.pay.client.request.CreatePaymentRequest;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * 验证支付请求转换器原样复制订单号与渠道字段，不在入口层丢弃或改写渠道。
 */
class PaymentRequestConverterTest {

    /** orderNo 和任意 channel 字符串都必须原样传到 client 契约。 */
    @Test
    void copiesOrderNoAndChannelVerbatim() {
        CreatePaymentRequestVO source = new CreatePaymentRequestVO();
        source.setOrderNo("ORD-70");
        source.setChannel("ALIPAY_TEST");

        CreatePaymentRequest target = PaymentRequestConverter.INSTANCE.toRequest(source);

        assertEquals("ORD-70", target.getOrderNo());
        assertEquals("ALIPAY_TEST", target.getChannel());
    }

    /** 整对象缺失时结果为 null；空对象与 null channel 也不补默认渠道。 */
    @Test
    void preservesNullsWithoutDefaultChannel() {
        assertNull(PaymentRequestConverter.INSTANCE.toRequest((CreatePaymentRequestVO) null));

        CreatePaymentRequest target = PaymentRequestConverter.INSTANCE.toRequest(new CreatePaymentRequestVO());

        assertNull(target.getOrderNo());
        assertNull(target.getChannel());
    }
}
