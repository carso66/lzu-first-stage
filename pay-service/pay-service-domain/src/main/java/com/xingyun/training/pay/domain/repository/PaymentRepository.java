package com.xingyun.training.pay.domain.repository;

import com.xingyun.training.pay.domain.model.payment.Payment;

import java.util.Optional;

/**
 * 支付单仓储接口（持久化契约，实现见第 7 步）。
 * 行锁和条件更新口径见技术方案 §7。
 *
 * @author : 训练项目组
 * @date : 2026-11-28
 */
public interface PaymentRepository {

    /** 按支付单号读取，不加锁；不存在返回 empty。 */
    Optional<Payment> findByPaymentNo(String paymentNo);

    /** 按订单号读取（一订单一支付单），不加锁；不存在返回 empty。 */
    Optional<Payment> findByOrderNo(String orderNo);

    /**
     * 按支付单号加行锁读取（SELECT ... FOR UPDATE）。
     * 必须在事务内调用，锁保持到事务提交或回滚；不存在返回 empty。
     */
    Optional<Payment> findByPaymentNoForUpdate(String paymentNo);

    /** 新增支付单并回填 id；仓储设置 epoch 毫秒时间戳与 version=0，唯一约束冲突原样抛出。 */
    Payment save(Payment payment);

    /**
     * 仅当状态为 INIT 时改为 SUCCESS，同时更新 updatedAt 并递增 version。
     * 影响 1 行返回 true，否则 false（不区分不存在或状态不符）。
     */
    boolean markSuccessIfInit(String paymentNo);
}
