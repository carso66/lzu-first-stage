package com.xingyun.training.pay.domain.repository;

import com.xingyun.training.pay.domain.aggregate.payment.root.Payment;

import java.util.Optional;

/**
 * <p> @description 支付单仓储接口。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 **/
public interface PaymentRepository {
    Optional<Payment> findByPaymentNo(String paymentNo);
    Optional<Payment> findByOrderNo(String orderNo);
    Payment save(Payment payment);
}
