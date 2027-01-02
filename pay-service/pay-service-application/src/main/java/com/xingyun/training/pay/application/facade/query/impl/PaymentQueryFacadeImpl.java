package com.xingyun.training.pay.application.facade.query.impl;

import com.xingyun.training.pay.application.converter.PaymentConverter;
import com.xingyun.training.pay.application.facade.domain.PaymentDomainFacade;
import com.xingyun.training.pay.application.facade.query.PaymentQueryFacade;
import com.xingyun.training.pay.client.response.PaymentResponse;
import com.xingyun.training.pay.domain.aggregate.payment.root.Payment;
import org.springframework.stereotype.Service;

/**
 * <p> @description 支付单查询门面实现。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
@Service
public class PaymentQueryFacadeImpl implements PaymentQueryFacade {

    private final PaymentDomainFacade paymentDomainFacade;

    public PaymentQueryFacadeImpl(PaymentDomainFacade paymentDomainFacade) {
        this.paymentDomainFacade = paymentDomainFacade;
    }

    @Override
    public PaymentResponse detail(String paymentNo) {
        Payment payment = paymentDomainFacade.getPayment(paymentNo);
        return PaymentConverter.INSTANCE.toResponse(payment);
    }
}
