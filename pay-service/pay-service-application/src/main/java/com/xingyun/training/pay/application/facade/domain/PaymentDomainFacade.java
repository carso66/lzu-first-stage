package com.xingyun.training.pay.application.facade.domain;

import com.xingyun.training.pay.domain.aggregate.payment.root.Payment;

/**
 * <p> @description 支付单域门面：单聚合原子能力组合。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
public interface PaymentDomainFacade {

    Payment createPayment(String orderNo, Long amount);

    Payment getPayment(String paymentNo);

    boolean markSuccess(String paymentNo);
}
