package com.xingyun.training.pay.application.facade.query.impl;

import com.xingyun.training.pay.application.facade.domain.PaymentDomainFacade;
import com.xingyun.training.pay.client.response.PaymentResponse;
import com.xingyun.training.pay.common.enums.payment.PaymentStatus;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import com.xingyun.training.pay.domain.aggregate.payment.root.Payment;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * <p> @description 支付单查询门面单元测试（Mockito，不启动 Spring）。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
class PaymentQueryFacadeImplTest {

    private final PaymentDomainFacade paymentDomainFacade = mock(PaymentDomainFacade.class);
    private final PaymentQueryFacadeImpl facade = new PaymentQueryFacadeImpl(paymentDomainFacade);

    @Test
    void detail_shouldReturnResponse() {
        Payment payment = new Payment();
        payment.setPaymentNo("P001");
        payment.setOrderNo("O001");
        payment.setAmount(1000L);
        payment.setStatus(PaymentStatus.INIT);
        when(paymentDomainFacade.getPayment("P001")).thenReturn(payment);

        PaymentResponse response = facade.detail("P001");

        assertEquals("P001", response.getPaymentNo());
        assertEquals(PaymentStatus.INIT.name(), response.getStatus());
    }

    @Test
    void detail_shouldThrowNotFound() {
        when(paymentDomainFacade.getPayment("P001")).thenThrow(new BizException(PayServiceErrorCode.PAYMENT_NOT_FOUND));

        BizException ex = assertThrows(BizException.class, () -> facade.detail("P001"));

        assertEquals(PayServiceErrorCode.PAYMENT_NOT_FOUND.getCode(), ex.getCode());
    }
}
