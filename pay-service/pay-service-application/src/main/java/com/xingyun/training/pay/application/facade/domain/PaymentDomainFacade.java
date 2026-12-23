package com.xingyun.training.pay.application.facade.domain;

import com.xingyun.training.pay.domain.model.payment.Payment;

import java.util.Optional;

/**
 * 支付领域能力门面：组合仓储，向应用用例提供聚合级操作并返回领域对象。
 * 实现类在第 9 步放到 domain.impl；Cmd/Query 编排层不得绕过门面直接调用仓储。
 */
public interface PaymentDomainFacade {

    /**
     * 插入支付单（唯一冲突由上层捕获后按 §7.2 重查）。
     * 实现须使用独立事务，确保唯一冲突异常从事务代理抛出后外层可安全重查。
     */
    Payment save(Payment payment);

    /**
     * 按支付单号查询；不存在抛 BizException(PAYMENT_NOT_FOUND 5101)。
     */
    Payment getByPaymentNo(String paymentNo);

    /**
     * SELECT ... FOR UPDATE 读取最新已提交的支付单并持有行锁；
     * 不存在抛 BizException(PAYMENT_NOT_FOUND 5101)。
     */
    Payment getByPaymentNoForUpdate(String paymentNo);

    /**
     * 按订单号查询其唯一支付单；不存在返回 Optional.empty()。
     */
    Optional<Payment> findByOrderNo(String orderNo);

    /**
     * 仅把 INIT 状态的支付单条件更新为 SUCCESS，返回影响行数是否等于 1；
     * 非 INIT 返回 false，不抛异常。
     */
    boolean markSuccessIfInit(String paymentNo);
}
