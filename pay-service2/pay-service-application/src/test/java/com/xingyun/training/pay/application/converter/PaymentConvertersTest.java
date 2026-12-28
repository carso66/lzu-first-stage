package com.xingyun.training.pay.application.converter;

import com.xingyun.training.pay.application.domain.request.payment.CreatePaymentRequestVO;
import com.xingyun.training.pay.application.domain.response.payment.PaymentResponseVO;
import com.xingyun.training.pay.client.domain.request.payment.CreatePaymentRequest;
import com.xingyun.training.pay.client.domain.response.payment.PaymentResponse;
import com.xingyun.training.pay.common.enums.payment.PaymentStatusEnum;
import com.xingyun.training.pay.domain.aggregate.payment.root.Payment;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * <p> @description 验证发起支付请求、支付聚合及 HTTP 响应的转换。
 *
 * @author : 李松岩
 * @date : 2026-12-24
 **/
class PaymentConvertersTest {

    @Test
    void mapsPaymentRequest() {
        // Arrange
        CreatePaymentRequestVO request = new CreatePaymentRequestVO();
        request.setOrderNo("ORD101");
        request.setChannel("MOCK");

        // Act
        CreatePaymentRequest result = PaymentRequestConverter.INSTANCE.toRequest(request);

        // Assert
        assertEquals("ORD101", result.getOrderNo());
        assertEquals("MOCK", result.getChannel());
    }

    @Test
    void mapsPaymentResponse() {
        // Arrange
        Payment payment = new Payment();
        payment.getPaymentInfo().setPaymentNo("PAY101");
        payment.getPaymentInfo().setOrderNo("ORD101");
        payment.getPaymentInfo().setAmount(4500L);
        payment.getPaymentInfo().setStatus(PaymentStatusEnum.SUCCESS);

        // Act
        PaymentResponse response = PaymentConverter.INSTANCE.toResponse(payment);
        PaymentResponseVO result = PaymentVOConverter.INSTANCE.toVO(response);

        // Assert
        assertEquals("PAY101", result.getPaymentNo());
        assertEquals("ORD101", result.getOrderNo());
        assertEquals(4500L, result.getAmount());
        assertEquals("SUCCESS", result.getStatus());
    }

    @Test
    void mapsMissingPaymentAndPaymentInfo() {
        // Arrange
        Payment payment = new Payment();
        payment.setPaymentInfo(null);

        // Act
        CreatePaymentRequest missingRequest = PaymentRequestConverter.INSTANCE.toRequest(null);
        PaymentResponse missingPayment = PaymentConverter.INSTANCE.toResponse(null);
        PaymentResponseVO missingResponse = PaymentVOConverter.INSTANCE.toVO(null);
        PaymentResponse partial = PaymentConverter.INSTANCE.toResponse(payment);

        // Assert
        assertNull(missingRequest);
        assertNull(missingPayment);
        assertNull(missingResponse);
        assertEquals(new PaymentResponse(), partial);
    }
}
