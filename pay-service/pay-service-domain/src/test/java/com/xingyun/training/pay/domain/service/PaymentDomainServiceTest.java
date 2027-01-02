package com.xingyun.training.pay.domain.service;

import com.xingyun.training.pay.common.enums.payment.PaymentStatus;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import com.xingyun.training.pay.domain.aggregate.payment.root.Payment;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * <p> @description 支付单领域服务单元测试（纯 JUnit 5，零容器）。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
class PaymentDomainServiceTest {

    @Test
    void assertCanMockSuccess_shouldPassWhenInit() {
        Payment payment = new Payment();
        payment.setStatus(PaymentStatus.INIT);
        PaymentDomainService.assertCanMockSuccess(payment);
    }

    @Test
    void assertCanMockSuccess_shouldPassIdempotentlyWhenSuccess() {
        Payment payment = new Payment();
        payment.setStatus(PaymentStatus.SUCCESS);
        PaymentDomainService.assertCanMockSuccess(payment);
    }

    @Test
    void assertCanMockSuccess_shouldThrowWhenFailed() {
        Payment payment = new Payment();
        payment.setStatus(PaymentStatus.FAILED);
        BizException ex = assertThrows(BizException.class, () -> PaymentDomainService.assertCanMockSuccess(payment));
        assertEquals(PayServiceErrorCode.INVALID_STATUS.getCode(), ex.getCode());
    }

    @Test
    void buildIdempotentKey_shouldReturnOrderNo() {
        assertEquals("O20261228001", PaymentDomainService.buildIdempotentKey("O20261228001"));
    }
}
