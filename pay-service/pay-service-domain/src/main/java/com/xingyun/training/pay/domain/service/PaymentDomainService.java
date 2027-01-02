package com.xingyun.training.pay.domain.service;

import com.xingyun.training.pay.common.enums.payment.PaymentStatus;
import com.xingyun.training.pay.common.exception.BizException;
import com.xingyun.training.pay.common.exception.PayServiceErrorCode;
import com.xingyun.training.pay.domain.aggregate.payment.root.Payment;

/**
 * <p> @description 支付单领域服务：状态校验与幂等键等静态纯函数。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
public final class PaymentDomainService {

    private PaymentDomainService() {
    }

    public static void assertCanMockSuccess(Payment payment) {
        if (payment.getStatus() == PaymentStatus.SUCCESS) {
            return;
        }
        if (payment.getStatus() != PaymentStatus.INIT) {
            throw new BizException(PayServiceErrorCode.INVALID_STATUS);
        }
    }

    public static String buildIdempotentKey(String orderNo) {
        return orderNo;
    }
}
