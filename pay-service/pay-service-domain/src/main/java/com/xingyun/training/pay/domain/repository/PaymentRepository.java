package com.xingyun.training.pay.domain.repository;

import com.xingyun.training.pay.domain.model.payment.Payment;

import java.util.Optional;

/**
 * 支付聚合的持久化契约。
 * <p>W3 本轮第 5 步补充支付单的条件更新。
 *
 * @author 训练项目组
 * @date 2026-11-28
 */
public interface PaymentRepository {
    /**
     * 按支付单号查询支付单。
     *
     * @param paymentNo 支付单号
     * @return 查到的支付单，不存在时返回空
     */
    Optional<Payment> findByPaymentNo(String paymentNo);

    /**
     * 按订单号查询该订单已有的唯一支付单。
     *
     * @param orderNo 订单号
     * @return 已有支付单，尚未创建时返回空
     */
    Optional<Payment> findByOrderNo(String orderNo);

    /**
     * 新增支付单，回填生成的主键。
     *
     * @param payment 待保存的支付单
     * @return 已保存的支付单
     */
    Payment save(Payment payment);

    /**
     * 按支付单号原子更新状态，只允许从 {@code INIT} 更新为 {@code SUCCESS}。
     *
     * @param paymentNo 已验证归属的支付单号
     * @return {@code 1} 表示更新成功，{@code 0} 表示条件未命中
     */
    int markSuccessIfInit(String paymentNo);
}
