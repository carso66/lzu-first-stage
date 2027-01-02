package com.xingyun.training.pay.application.converter;

import com.xingyun.training.pay.application.domain.response.payment.PaymentResponseVO;
import com.xingyun.training.pay.client.response.PaymentResponse;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * <p> @description 单元测试：PaymentVOConverterTest，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
class PaymentVOConverterTest {

    @Test
    void toVOShouldMapAllFields() {
        // Arrange
        PaymentResponse response = new PaymentResponse();
        response.setPaymentNo("P123");
        response.setOrderNo("O123");
        response.setAmount(1900L);
        response.setStatus("INIT");

        // Act
        PaymentResponseVO vo = PaymentVOConverter.INSTANCE.toVO(response);

        // Assert
        assertEquals("P123", vo.getPaymentNo());
        assertEquals("O123", vo.getOrderNo());
        assertEquals(1900L, vo.getAmount());
        assertEquals("INIT", vo.getStatus());
    }

    @Test
    void toVOShouldReturnNullWhenInputIsNull() {
        // Act / Assert
        assertNull(PaymentVOConverter.INSTANCE.toVO(null));
    }
}
