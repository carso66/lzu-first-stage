package com.xingyun.training.pay.domain.aggregate.payment.repository;

import com.xingyun.training.pay.domain.aggregate.payment.root.Payment;

import java.util.Optional;

/**
 * <p> @description 支付单仓储接口。
 *
 * @author : 李松岩
 * @date : 2026-12-23
 **/
public interface PaymentRepository {

    /** 按支付单号查询，缺失时返回 Optional.empty()。 */
    Optional<Payment> findByPaymentNo(String paymentNo);

    /** 按订单号查询，缺失时返回 Optional.empty()。 */
    Optional<Payment> findByOrderNo(String orderNo);

    /** 仅新增聚合并回填自增主键。 */
    Payment save(Payment payment);
}
