package com.xingyun.training.pay.application.converter;

import com.xingyun.training.pay.application.domain.request.payment.CreatePaymentRequestVO;
import com.xingyun.training.pay.client.request.CreatePaymentRequest;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * <p> @description 单元测试：PaymentRequestConverterTest，按 AAA（Arrange / Act / Assert）组织。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
class PaymentRequestConverterTest {

    @Test
    void toRequestShouldMapAllFields() {
        // Arrange
        CreatePaymentRequestVO vo = new CreatePaymentRequestVO();
        vo.setOrderNo("O123");
        vo.setChannel("WECHAT");

        // Act
        CreatePaymentRequest request = PaymentRequestConverter.INSTANCE.toRequest(vo);

        // Assert
        assertEquals("O123", request.getOrderNo());
        assertEquals("WECHAT", request.getChannel());
    }

    @Test
    void toRequestShouldReturnNullWhenInputIsNull() {
        // Act / Assert
        assertNull(PaymentRequestConverter.INSTANCE.toRequest(null));
    }
}
