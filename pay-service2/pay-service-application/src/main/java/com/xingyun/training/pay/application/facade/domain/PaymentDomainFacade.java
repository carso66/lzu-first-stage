package com.xingyun.training.pay.application.facade.domain;

import com.xingyun.training.pay.domain.aggregate.payment.root.Payment;

import java.util.Optional;

/**
 * <p> @description 支付领域门面，定义支付单的查询、持久化与条件流转。
 *
 * @author : 李松岩
 * @date : 2026-12-23
 **/
public interface PaymentDomainFacade {

    /** 按支付单号读取支付单，无匹配记录时抛出 PAYMENT_NOT_FOUND。 */
    Payment getByPaymentNo(String paymentNo);

    /** 取得订单锁后，按订单号加锁读取支付单，尚未创建时返回 Optional.empty()。 */
    Optional<Payment> findByOrderNoForUpdate(String orderNo);

    /** 取得订单锁后，按支付单号及订单号加锁重读，无匹配时抛出 PAYMENT_NOT_FOUND。 */
    Payment lockByPaymentNoAndOrderNo(String paymentNo, String orderNo);

    /** 新增初始化支付单，返回回填主键后的支付聚合。 */
    Payment save(Payment payment);

    /** 将已锁定的支付单从 INIT 条件更新为 SUCCESS，未恰好更新一行时抛出 INVALID_STATUS。 */
    void markSuccess(Payment payment);

    /** 将已锁定的支付单从 INIT 条件更新为 FAILED，未恰好更新一行时抛出 INVALID_STATUS。 */
    void markFailed(Payment payment);
}
