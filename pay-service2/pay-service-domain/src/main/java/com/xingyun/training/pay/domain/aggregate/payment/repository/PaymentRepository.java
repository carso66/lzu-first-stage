package com.xingyun.training.pay.domain.aggregate.payment.repository;

import com.xingyun.training.pay.domain.aggregate.payment.root.Payment;

import java.util.Optional;

/**
 * <p> @description 支付单仓储契约，负责查询、新增及状态机条件更新。
 *
 * @author : 李松岩
 * @date : 2026-12-23
 **/
public interface PaymentRepository {

    /** 按支付单号查询，无匹配时返回 Optional.empty()。 */
    Optional<Payment> findByPaymentNo(String paymentNo);

    /** 按订单号查询，无匹配时返回 Optional.empty()。 */
    Optional<Payment> findByOrderNo(String orderNo);

    /** 取得订单锁后在同一事务内按订单号加锁重读，无记录时返回 Optional.empty()。 */
    Optional<Payment> findByOrderNoForUpdate(String orderNo);

    /** 取得订单锁后按支付单号和订单号加锁重读，无匹配时返回 Optional.empty()。 */
    Optional<Payment> findByPaymentNoAndOrderNoForUpdate(String paymentNo, String orderNo);

    /** 仅新增并回填主键，由 payment_no 和 order_no 唯一索引兜底。 */
    Payment save(Payment payment);

    /** 按支付单号、订单号及 INIT 条件更新为 SUCCESS，更新毫秒时间，返回影响行数。 */
    int markSuccess(String paymentNo, String orderNo, Long updatedAt);

    /** 按支付单号、订单号及 INIT 条件更新为 FAILED，更新毫秒时间，返回影响行数。 */
    int markFailed(String paymentNo, String orderNo, Long updatedAt);
}
